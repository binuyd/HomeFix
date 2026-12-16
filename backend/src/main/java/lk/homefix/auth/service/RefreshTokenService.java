package lk.homefix.auth.service;

import lk.homefix.auth.domain.RefreshToken;
import lk.homefix.auth.dto.RefreshTokenRotation;
import lk.homefix.auth.repo.RefreshTokenRepository;
import lk.homefix.user.domain.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Issues, validates and rotates opaque refresh credentials in the auth module.
 *
 * <p>Raw credentials are returned only when first issued. Database lookups use a
 * deterministic SHA-256 digest, while row locking makes rotation single-use.</p>
 */
@Service
public class RefreshTokenService {

    private static final int TOKEN_BYTES = 32;
    private static final Base64.Encoder TOKEN_ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final RefreshTokenRepository refreshTokenRepository;
    private final SecureRandom secureRandom;
    private final Clock clock;
    private final Duration refreshTokenTtl;

    /**
     * Creates the refresh-token service with secure randomness and configured expiry.
     *
     * @param refreshTokenRepository persisted refresh-token records
     * @param clock UTC clock used for expiry and revocation timestamps
     * @param refreshTokenTtl refresh credential lifetime, normally 30 days
     * @throws IllegalArgumentException if the configured lifetime is not positive
     */
    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            Clock clock,
            @Value("${homefix.jwt.refresh-token-ttl:P30D}") Duration refreshTokenTtl
    ) {
        if (refreshTokenTtl.isZero() || refreshTokenTtl.isNegative()) {
            throw new IllegalArgumentException("Refresh token lifetime must be positive");
        }
        this.refreshTokenRepository = refreshTokenRepository;
        this.secureRandom = new SecureRandom();
        this.clock = clock;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    /**
     * Issues a cryptographically random refresh token and persists only its digest.
     *
     * @param user account receiving the refresh session
     * @return newly issued raw token and its expiry
     */
    @Transactional
    public RefreshTokenRotation issue(User user) {
        Instant expiresAt = clock.instant().plus(refreshTokenTtl);
        String rawToken = generateRawToken();
        refreshTokenRepository.save(new RefreshToken(user, hash(rawToken), expiresAt));
        return new RefreshTokenRotation(user, rawToken, expiresAt);
    }

    /**
     * Validates whether a raw token is still active without returning its stored record.
     *
     * @param rawToken presented refresh credential
     * @return true only when the digest exists, is unrevoked and has not expired
     */
    @Transactional(readOnly = true)
    public boolean isValid(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return false;
        }
        return refreshTokenRepository.existsByTokenHashAndRevokedAtIsNullAndExpiresAtAfterAndUserEnabledTrue(
                hash(rawToken),
                clock.instant()
        );
    }

    /**
     * Validates and atomically rotates a refresh token.
     *
     * <p>The existing row is locked before checking and revoking it. This prevents
     * parallel requests from replaying the same token to obtain multiple sessions.</p>
     *
     * @param rawToken presented refresh credential
     * @return replacement credential when the presented token is active
     */
    @Transactional
    public Optional<RefreshTokenRotation> rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }

        Instant now = clock.instant();
        Optional<RefreshToken> existing = refreshTokenRepository.findByTokenHashForUpdate(hash(rawToken));
        if (existing.isEmpty()
                || !existing.get().isActiveAt(now)
                || !existing.get().getUser().isEnabled()) {
            return Optional.empty();
        }

        RefreshToken current = existing.get();
        current.revoke(now);
        return Optional.of(issue(current.getUser()));
    }

    private String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return TOKEN_ENCODER.encodeToString(bytes);
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
