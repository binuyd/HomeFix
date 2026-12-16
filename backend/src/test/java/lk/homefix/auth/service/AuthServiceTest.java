package lk.homefix.auth.service;

import lk.homefix.auth.dto.RegisterRequest;
import lk.homefix.common.exception.ConflictException;
import lk.homefix.common.exception.ForbiddenException;
import lk.homefix.user.domain.Role;
import lk.homefix.user.domain.User;
import lk.homefix.user.repo.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests registration rules without requiring a database or exposing raw credentials.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    /**
     * Registers a normalized customer email and persists only an encoded password.
     */
    @Test
    @DisplayName("register normalizes email and stores encoded password")
    void registerNormalizesEmailAndEncodesPassword() {
        RegisterRequest request = new RegisterRequest(
                "  User@Example.Test ",
                "strong-password",
                " HomeFix User ",
                "+94770000000",
                Role.CUSTOMER
        );
        when(userRepository.existsByEmail("user@example.test")).thenReturn(false);
        when(passwordEncoder.encode("strong-password")).thenReturn("bcrypt-hash");
        when(userRepository.save(org.mockito.ArgumentMatchers.any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getEmail()).isEqualTo("user@example.test");
        assertThat(savedUser.getPasswordHash()).isEqualTo("bcrypt-hash");
        assertThat(savedUser.getPasswordHash()).isNotEqualTo(request.password());
        assertThat(savedUser.getFullName()).isEqualTo("HomeFix User");
        assertThat(response.email()).isEqualTo("user@example.test");
        assertThat(response.role()).isEqualTo(Role.CUSTOMER);
        verify(passwordEncoder).encode(request.password());
    }

    /**
     * Blocks registration when the normalized email is already in use.
     */
    @Test
    @DisplayName("duplicate email returns conflict without hashing or saving")
    void duplicateEmailIsRejected() {
        RegisterRequest request = new RegisterRequest(
                "Existing@Example.Test",
                "strong-password",
                "Duplicate User",
                null,
                Role.TECHNICIAN
        );
        when(userRepository.existsByEmail("existing@example.test")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("An account with this email already exists");

        verify(passwordEncoder, never()).encode(org.mockito.ArgumentMatchers.anyString());
        verify(userRepository, never()).save(org.mockito.ArgumentMatchers.any(User.class));
    }

    /**
     * Prevents self-registration from granting administrative privileges.
     */
    @Test
    @DisplayName("admin role cannot be used for self-registration")
    void adminSelfRegistrationIsRejected() {
        RegisterRequest request = new RegisterRequest(
                "admin@example.test",
                "strong-password",
                "Self Registered Admin",
                null,
                Role.ADMIN
        );

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Administrative accounts cannot be self-registered");

        verify(userRepository, never()).existsByEmail(org.mockito.ArgumentMatchers.anyString());
        verify(passwordEncoder, never()).encode(org.mockito.ArgumentMatchers.anyString());
        verify(userRepository, never()).save(org.mockito.ArgumentMatchers.any(User.class));
    }
}
