package lk.homefix.auth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lk.homefix.auth.dto.AccessTokenClaims;
import lk.homefix.user.domain.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Covers HS256 access-token claims, expiration and invalid-token rejection.
 */
class JwtServiceTest {

    private static final String SECRET = "jwt-test-secret-with-at-least-32-bytes-long";
    private static final Instant NOW = Instant.parse("2026-12-16T06:00:00Z");

    /**
     * Confirms generated access tokens carry identity claims and the configured TTL.
     */
    @Test
    @DisplayName("generated access token contains identity claims and 15-minute expiry")
    void generatesAndValidatesAccessToken() {
        JwtService jwtService = service(Duration.ofMinutes(15), Clock.fixed(NOW, ZoneOffset.UTC));
        UUID userId = UUID.fromString("60a21a26-3a4b-4899-b0a2-38d61a234098");

        String token = jwtService.generateAccessToken(userId, "person@example.test", Role.CUSTOMER);
        AccessTokenClaims claims = jwtService.validateAccessToken(token).orElseThrow();

        assertThat(claims.subject()).isEqualTo(userId);
        assertThat(claims.email()).isEqualTo("person@example.test");
        assertThat(claims.role()).isEqualTo(Role.CUSTOMER);
        assertThat(claims.issuedAt()).isEqualTo(NOW);
        assertThat(claims.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
    }

    /**
     * Rejects modified signatures and malformed compact token strings.
     */
    @Test
    @DisplayName("tampered and malformed access tokens are rejected")
    void rejectsTamperedAndMalformedTokens() {
        JwtService jwtService = service(Duration.ofMinutes(15), Clock.fixed(NOW, ZoneOffset.UTC));
        String token = jwtService.generateAccessToken(UUID.randomUUID(), "person@example.test", Role.TECHNICIAN);
        String[] parts = token.split("\\.");
        String changedFirstSignatureCharacter = parts[2].startsWith("A") ? "B" : "A";
        String tamperedToken = parts[0] + "." + parts[1] + "."
                + changedFirstSignatureCharacter + parts[2].substring(1);

        assertThat(jwtService.validateAccessToken(tamperedToken)).isEmpty();
        assertThat(jwtService.validateAccessToken("not-a-jwt")).isEmpty();
        assertThat(jwtService.validateAccessToken(null)).isEmpty();
    }

    /**
     * Rejects tokens after their expiration timestamp.
     */
    @Test
    @DisplayName("expired access token is rejected")
    void rejectsExpiredToken() {
        Clock issueClock = Clock.fixed(NOW, ZoneOffset.UTC);
        JwtService issuer = service(Duration.ofMinutes(1), issueClock);
        String token = issuer.generateAccessToken(UUID.randomUUID(), "person@example.test", Role.CUSTOMER);
        JwtService validator = service(
                Duration.ofMinutes(15),
                Clock.fixed(NOW.plus(Duration.ofMinutes(1)), ZoneOffset.UTC)
        );

        assertThat(validator.validateAccessToken(token)).isEmpty();
    }

    /**
     * Fails fast when a weak HMAC key or non-positive token lifetime is configured.
     */
    @Test
    @DisplayName("invalid signing key and token lifetime are rejected")
    void rejectsUnsafeConfiguration() {
        assertThatThrownBy(() -> new JwtService(
                "short",
                Duration.ofMinutes(15),
                new ObjectMapper(),
                Clock.systemUTC()
        )).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service(Duration.ZERO, Clock.systemUTC()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private JwtService service(Duration ttl, Clock clock) {
        return new JwtService(SECRET, ttl, new ObjectMapper(), clock);
    }
}
