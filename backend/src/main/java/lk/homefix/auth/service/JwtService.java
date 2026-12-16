package lk.homefix.auth.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.homefix.auth.dto.AccessTokenClaims;
import lk.homefix.user.domain.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

/**
 * Issues and validates signed HS256 access tokens for the auth module.
 *
 * <p>The secret must be supplied through {@code HOMEFIX_JWT_SECRET}; no source
 * code fallback is used, so deployment cannot silently run with a predictable key.</p>
 */
@Service
public class JwtService {

    private static final String ALGORITHM = "HS256";
    private static final String ISSUER = "homefix";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final SecretKeySpec signingKey;
    private final Duration accessTokenTtl;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    /**
     * Creates the access-token service from environment-backed configuration.
     *
     * @param secret HMAC signing secret, at least 32 UTF-8 bytes
     * @param accessTokenTtl access token lifetime, normally 15 minutes
     * @param objectMapper JSON serializer used for the compact token format
     * @param clock UTC clock used for issue and expiry checks
     * @throws IllegalArgumentException if the secret or TTL is insecure
     */
    public JwtService(
            @Value("${homefix.jwt.secret:}") String secret,
            @Value("${homefix.jwt.access-token-ttl:PT15M}") Duration accessTokenTtl,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalArgumentException("HOMEFIX_JWT_SECRET must contain at least 32 UTF-8 bytes");
        }
        if (accessTokenTtl.isZero() || accessTokenTtl.isNegative()) {
            throw new IllegalArgumentException("Access token lifetime must be positive");
        }
        this.signingKey = new SecretKeySpec(secretBytes, "HmacSHA256");
        this.accessTokenTtl = accessTokenTtl;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    /**
     * Generates a compact HS256 access token for an authenticated HomeFix user.
     *
     * @param userId account UUID used as the token subject
     * @param email normalized account email
     * @param role account authorization role
     * @return signed JWT with issue and expiry timestamps
     */
    public String generateAccessToken(UUID userId, String email, Role role) {
        Instant issuedAt = clock.instant();
        Instant expiresAt = issuedAt.plus(accessTokenTtl);
        try {
            String header = encodeJson(objectMapper.writeValueAsBytes(
                    new TokenHeader(ALGORITHM, "JWT")
            ));
            String payload = encodeJson(objectMapper.writeValueAsBytes(
                    new TokenPayload(userId.toString(), email, role.name(),
                            issuedAt.getEpochSecond(), expiresAt.getEpochSecond(), ISSUER)
            ));
            String signingInput = header + "." + payload;
            return signingInput + "." + ENCODER.encodeToString(sign(signingInput));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize access token claims", exception);
        }
    }

    /**
     * Validates token structure, algorithm, signature, issuer and time claims.
     *
     * <p>Invalid or expired tokens produce an empty result so the future security
     * filter can reject them without treating attacker-controlled token content as
     * an application error.</p>
     *
     * @param token compact JWT presented by a client
     * @return validated claims, or empty for a malformed, invalid or expired token
     */
    public Optional<AccessTokenClaims> validateAccessToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        String[] parts = token.split("\\.", -1);
        if (parts.length != 3 || parts[0].isBlank() || parts[1].isBlank() || parts[2].isBlank()) {
            return Optional.empty();
        }

        try {
            JsonNode header = objectMapper.readTree(DECODER.decode(parts[0]));
            if (!ALGORITHM.equals(header.path("alg").asText())
                    || !"JWT".equals(header.path("typ").asText())) {
                return Optional.empty();
            }

            byte[] suppliedSignature = DECODER.decode(parts[2]);
            byte[] expectedSignature = sign(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(expectedSignature, suppliedSignature)) {
                return Optional.empty();
            }

            JsonNode payload = objectMapper.readTree(DECODER.decode(parts[1]));
            if (!ISSUER.equals(payload.path("iss").asText())) {
                return Optional.empty();
            }

            UUID subject = UUID.fromString(payload.path("sub").asText());
            String email = payload.path("email").asText();
            Role role = Role.valueOf(payload.path("role").asText());
            Instant issuedAt = Instant.ofEpochSecond(payload.path("iat").longValue());
            Instant expiresAt = Instant.ofEpochSecond(payload.path("exp").longValue());
            Instant now = clock.instant();
            if (email.isBlank() || issuedAt.isAfter(now) || !expiresAt.isAfter(now)) {
                return Optional.empty();
            }

            return Optional.of(new AccessTokenClaims(subject, email, role, issuedAt, expiresAt));
        } catch (IOException | IllegalArgumentException | DateTimeException exception) {
            return Optional.empty();
        }
    }

    private String encodeJson(byte[] value) {
        return ENCODER.encodeToString(value);
    }

    private byte[] sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(signingKey);
            return mac.doFinal(signingInput.getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is unavailable", exception);
        }
    }

    private record TokenHeader(String alg, String typ) {
    }

    private record TokenPayload(
            String sub,
            String email,
            String role,
            long iat,
            long exp,
            String iss
    ) {
    }
}
