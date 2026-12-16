package lk.homefix.auth.service;

import lk.homefix.auth.dto.AuthTokenResponse;
import lk.homefix.auth.dto.RefreshRequest;
import lk.homefix.auth.dto.RefreshTokenRotation;
import lk.homefix.common.exception.UnauthorizedException;
import lk.homefix.user.domain.Role;
import lk.homefix.user.domain.User;
import lk.homefix.user.repo.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies refresh requests issue a new token pair only after successful rotation.
 */
@ExtendWith(MockitoExtension.class)
class AuthRefreshServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    /**
     * Exchanges an active refresh credential for a new access token and replacement.
     */
    @Test
    @DisplayName("active refresh token returns a new bearer token pair")
    void refreshesActiveCredential() {
        UUID userId = UUID.fromString("6c4df391-584d-4c67-b755-90baa73f711a");
        User user = org.mockito.Mockito.mock(User.class);
        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn("person@example.test");
        when(user.getFullName()).thenReturn("HomeFix User");
        when(user.getPhone()).thenReturn(null);
        when(user.getRole()).thenReturn(Role.CUSTOMER);
        when(refreshTokenService.rotate("active-refresh-token"))
                .thenReturn(Optional.of(new RefreshTokenRotation(user, "replacement-refresh-token", Instant.MAX)));
        when(jwtService.generateAccessToken(userId, "person@example.test", Role.CUSTOMER))
                .thenReturn("replacement-access-token");

        AuthTokenResponse response = authService().refresh(new RefreshRequest("active-refresh-token"));

        assertThat(response.accessToken()).isEqualTo("replacement-access-token");
        assertThat(response.refreshToken()).isEqualTo("replacement-refresh-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("person@example.test");
        verify(refreshTokenService).rotate("active-refresh-token");
        verify(jwtService).generateAccessToken(userId, "person@example.test", Role.CUSTOMER);
    }

    /**
     * Rejects expired, revoked or replayed refresh tokens and creates no access token.
     */
    @Test
    @DisplayName("inactive or reused refresh token returns unauthorized")
    void rejectsInactiveCredential() {
        when(refreshTokenService.rotate("inactive-refresh-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService().refresh(new RefreshRequest("inactive-refresh-token")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid or expired refresh token");

        verify(jwtService, never()).generateAccessToken(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any()
        );
    }

    private AuthService authService() {
        return new AuthService(userRepository, passwordEncoder, jwtService, refreshTokenService);
    }
}
