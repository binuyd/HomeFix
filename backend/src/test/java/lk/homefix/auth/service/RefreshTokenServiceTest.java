package lk.homefix.auth.service;

import lk.homefix.auth.domain.RefreshToken;
import lk.homefix.auth.dto.RefreshTokenRotation;
import lk.homefix.auth.repo.RefreshTokenRepository;
import lk.homefix.user.domain.Role;
import lk.homefix.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies refresh token secrecy, expiry and single-use rotation semantics.
 */
@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-16T06:00:00Z");
    private static final Pattern SHA_256_HEX = Pattern.compile("[0-9a-f]{64}");

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenService refreshTokenService;

    /**
     * Uses a fixed clock so token expiry and revocation assertions are deterministic.
     */
    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenService(
                refreshTokenRepository,
                Clock.fixed(NOW, ZoneOffset.UTC),
                Duration.ofDays(30)
        );
    }

    /**
     * Issues a random opaque token but persists only a fixed-size SHA-256 digest.
     */
    @Test
    @DisplayName("issued refresh token is opaque and only its digest is saved")
    void issueStoresOnlyTokenDigest() {
        User user = user();
        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RefreshTokenRotation issued = refreshTokenService.issue(user);

        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        RefreshToken stored = tokenCaptor.getValue();
        assertThat(issued.refreshToken()).isNotBlank();
        assertThat(issued.refreshToken()).hasSize(43);
        assertThat(stored.getTokenHash()).matches(SHA_256_HEX);
        assertThat(stored.getTokenHash()).isNotEqualTo(issued.refreshToken());
        assertThat(stored.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(30)));
        assertThat(stored.getUser()).isSameAs(user);
    }

    /**
     * Rotates an active token once and marks the prior token revoked.
     */
    @Test
    @DisplayName("active refresh token rotates and revokes its previous record")
    void rotatesActiveToken() {
        User user = user();
        RefreshToken current = new RefreshToken(user, "a".repeat(64), NOW.plus(Duration.ofDays(5)));
        when(refreshTokenRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(current));
        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Optional<RefreshTokenRotation> rotated = refreshTokenService.rotate("presented-refresh-token");

        assertThat(rotated).isPresent();
        assertThat(rotated.orElseThrow().user()).isSameAs(user);
        assertThat(rotated.orElseThrow().refreshToken()).isNotEqualTo("presented-refresh-token");
        assertThat(current.getRevokedAt()).isEqualTo(NOW);
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    /**
     * Rejects revoked, expired, unknown and blank refresh credentials without issuing a replacement.
     */
    @Test
    @DisplayName("inactive refresh tokens cannot be rotated")
    void rejectsInactiveTokens() {
        User user = user();
        RefreshToken revoked = new RefreshToken(user, "b".repeat(64), NOW.plus(Duration.ofDays(1)));
        revoked.revoke(NOW.minusSeconds(1));
        RefreshToken expired = new RefreshToken(user, "c".repeat(64), NOW);
        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(revoked), Optional.of(expired), Optional.empty());

        assertThat(refreshTokenService.rotate("revoked")).isEmpty();
        assertThat(refreshTokenService.rotate("expired")).isEmpty();
        assertThat(refreshTokenService.rotate("unknown")).isEmpty();
        assertThat(refreshTokenService.rotate(" ")).isEmpty();
        verify(refreshTokenRepository, never()).save(any(RefreshToken.class));
    }

    /**
     * Delegates active-token validation using the digest and current time.
     */
    @Test
    @DisplayName("validation checks digest, revocation state and expiry")
    void validatesUsingStoredDigest() {
        when(refreshTokenRepository.existsByTokenHashAndRevokedAtIsNullAndExpiresAtAfterAndUserEnabledTrue(
                anyString(),
                any(Instant.class)
        )).thenReturn(true);

        assertThat(refreshTokenService.isValid("raw-refresh-token")).isTrue();
        assertThat(refreshTokenService.isValid(null)).isFalse();
        assertThat(refreshTokenService.isValid(" ")).isFalse();
        verify(refreshTokenRepository).existsByTokenHashAndRevokedAtIsNullAndExpiresAtAfterAndUserEnabledTrue(
                org.mockito.ArgumentMatchers.matches("[0-9a-f]{64}"),
                org.mockito.ArgumentMatchers.eq(NOW)
        );
    }

    private User user() {
        return new User("person@example.test", "bcrypt-hash", "Test User", null, Role.CUSTOMER);
    }
}
