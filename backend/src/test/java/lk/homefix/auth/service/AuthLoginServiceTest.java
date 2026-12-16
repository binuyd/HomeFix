package lk.homefix.auth.service;

import lk.homefix.auth.dto.AuthTokenResponse;
import lk.homefix.auth.dto.LoginRequest;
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
 * Verifies successful login token issuance and rejection of invalid credentials.
 */
@ExtendWith(MockitoExtension.class)
class AuthLoginServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    /**
     * Issues both credentials for a matching enabled account and normalized email.
     */
    @Test
    @DisplayName("valid login returns access token, refresh token and safe user")
    void validCredentialsIssueTokenPair() {
        UUID userId = UUID.fromString("6c4df391-584d-4c67-b755-90baa73f711a");
        User user = org.mockito.Mockito.mock(User.class);
        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn("person@example.test");
        when(user.getFullName()).thenReturn("HomeFix User");
        when(user.getPhone()).thenReturn(null);
        when(user.getRole()).thenReturn(Role.CUSTOMER);
        when(user.isEnabled()).thenReturn(true);
        when(user.getPasswordHash()).thenReturn("bcrypt-hash");
        when(userRepository.findByEmail("person@example.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("strong-password", "bcrypt-hash")).thenReturn(true);
        when(jwtService.generateAccessToken(userId, "person@example.test", Role.CUSTOMER))
                .thenReturn("signed-access-token");
        when(refreshTokenService.issue(user))
                .thenReturn(new RefreshTokenRotation(user, "opaque-refresh-token", Instant.MAX));

        AuthTokenResponse response = new AuthService(
                userRepository,
                passwordEncoder,
                jwtService,
                refreshTokenService
        ).login(new LoginRequest(" Person@Example.Test ", "strong-password"));

        assertThat(response.accessToken()).isEqualTo("signed-access-token");
        assertThat(response.refreshToken()).isEqualTo("opaque-refresh-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("person@example.test");
        verify(refreshTokenService).issue(user);
    }

    /**
     * Rejects incorrect passwords without issuing access or refresh credentials.
     */
    @Test
    @DisplayName("incorrect password returns unauthorized and issues no tokens")
    void incorrectPasswordIsRejected() {
        User user = org.mockito.Mockito.mock(User.class);
        when(userRepository.findByEmail("person@example.test")).thenReturn(Optional.of(user));
        when(user.isEnabled()).thenReturn(true);
        when(user.getPasswordHash()).thenReturn("bcrypt-hash");
        when(passwordEncoder.matches("wrong-password", "bcrypt-hash")).thenReturn(false);

        assertThatThrownBy(() -> new AuthService(
                userRepository,
                passwordEncoder,
                jwtService,
                refreshTokenService
        ).login(new LoginRequest("person@example.test", "wrong-password")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");

        verify(jwtService, never()).generateAccessToken(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any()
        );
        verify(refreshTokenService, never()).issue(org.mockito.ArgumentMatchers.any(User.class));
    }

    /**
     * Uses the same authentication failure for unknown and disabled accounts.
     */
    @Test
    @DisplayName("unknown or disabled account is rejected with a generic message")
    void unknownAndDisabledAccountsAreRejected() {
        User disabledUser = org.mockito.Mockito.mock(User.class);
        when(userRepository.findByEmail("missing@example.test")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("disabled@example.test")).thenReturn(Optional.of(disabledUser));
        when(disabledUser.isEnabled()).thenReturn(false);

        AuthService authService = new AuthService(
                userRepository,
                passwordEncoder,
                jwtService,
                refreshTokenService
        );

        assertThatThrownBy(() -> authService.login(new LoginRequest("missing@example.test", "password")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
        assertThatThrownBy(() -> authService.login(new LoginRequest("disabled@example.test", "password")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
        verify(passwordEncoder, never()).matches(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString()
        );
        verify(refreshTokenService, never()).issue(org.mockito.ArgumentMatchers.any(User.class));
    }
}
