package lk.homefix.auth.web;

import lk.homefix.auth.dto.RegisterRequest;
import lk.homefix.auth.dto.AuthTokenResponse;
import lk.homefix.auth.dto.RefreshRequest;
import lk.homefix.auth.service.AuthService;
import lk.homefix.common.exception.ConflictException;
import lk.homefix.common.exception.ForbiddenException;
import lk.homefix.common.exception.UnauthorizedException;
import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.user.domain.Role;
import lk.homefix.user.dto.UserResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises the registration HTTP contract, validation and domain error mapping.
 */
@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    /**
     * Builds MVC with the production controller and exception advice.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new RestExceptionHandler())
                .build();
    }

    /**
     * Returns 201 and a safe account response for valid registration input.
     */
    @Test
    @DisplayName("valid registration request returns 201 with safe user data")
    void registersValidRequest() throws Exception {
        when(authService.register(any(RegisterRequest.class))).thenReturn(
                new UserResponse(
                        UUID.fromString("60a21a26-3a4b-4899-b0a2-38d61a234098"),
                        "person@example.test",
                        "HomeFix User",
                        null,
                        Role.CUSTOMER
                )
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "person@example.test",
                                  "password": "strong-password",
                                  "fullName": "HomeFix User",
                                  "role": "CUSTOMER"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("60a21a26-3a4b-4899-b0a2-38d61a234098"))
                .andExpect(jsonPath("$.email").value("person@example.test"))
                .andExpect(jsonPath("$.fullName").value("HomeFix User"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        verify(authService).register(any(RegisterRequest.class));
    }

    /**
     * Returns the shared 400 error envelope without invoking the service for invalid input.
     */
    @Test
    @DisplayName("invalid registration fields return validation error")
    void rejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "not-an-email",
                                  "password": "short",
                                  "fullName": "",
                                  "role": "CUSTOMER"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/register"))
                .andExpect(jsonPath("$.details.length()").value(3));

        verifyNoInteractions(authService);
    }

    /**
     * Maps duplicate account conflicts from the service to the shared 409 response.
     */
    @Test
    @DisplayName("duplicate email conflict returns 409")
    void mapsDuplicateEmailConflict() throws Exception {
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new ConflictException("An account with this email already exists"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "person@example.test",
                                  "password": "strong-password",
                                  "fullName": "HomeFix User",
                                  "role": "CUSTOMER"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    /**
     * Maps blocked administrative self-registration to the shared 403 response.
     */
    @Test
    @DisplayName("admin self-registration returns 403")
    void mapsAdminSelfRegistrationForbidden() throws Exception {
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new ForbiddenException("Administrative accounts cannot be self-registered"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin@example.test",
                                  "password": "strong-password",
                                  "fullName": "Self Registered Admin",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    /**
     * Returns both credentials and safe user details for a successful login.
     */
    @Test
    @DisplayName("valid login returns 200 with token pair and no password fields")
    void logsInValidUser() throws Exception {
        when(authService.login(any())).thenReturn(new AuthTokenResponse(
                "access-token",
                "refresh-token",
                "Bearer",
                new UserResponse(
                        UUID.fromString("60a21a26-3a4b-4899-b0a2-38d61a234098"),
                        "person@example.test",
                        "HomeFix User",
                        null,
                        Role.CUSTOMER
                )
        ));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "person@example.test",
                                  "password": "strong-password"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    /**
     * Maps invalid login credentials to HTTP 401 without leaking account details.
     */
    @Test
    @DisplayName("invalid login credentials return generic unauthorized response")
    void rejectsInvalidLogin() throws Exception {
        when(authService.login(any()))
                .thenThrow(new UnauthorizedException("Invalid email or password"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "person@example.test",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    /**
     * Returns a new token pair for a valid refresh request.
     */
    @Test
    @DisplayName("valid refresh request returns replacement token pair")
    void refreshesValidToken() throws Exception {
        when(authService.refresh(any(RefreshRequest.class))).thenReturn(new AuthTokenResponse(
                "new-access-token",
                "new-refresh-token",
                "Bearer",
                new UserResponse(
                        UUID.fromString("60a21a26-3a4b-4899-b0a2-38d61a234098"),
                        "person@example.test",
                        "HomeFix User",
                        null,
                        Role.CUSTOMER
                )
        ));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "old-refresh-token"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access-token"))
                .andExpect(jsonPath("$.refreshToken").value("new-refresh-token"))
                .andExpect(jsonPath("$.user.email").value("person@example.test"));

        verify(authService).refresh(any(RefreshRequest.class));
    }

    /**
     * Maps replayed or expired refresh tokens to the standard unauthorized response.
     */
    @Test
    @DisplayName("invalid refresh request token returns 401")
    void rejectsInvalidRefreshToken() throws Exception {
        when(authService.refresh(any(RefreshRequest.class)))
                .thenThrow(new UnauthorizedException("Invalid or expired refresh token"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "replayed-refresh-token"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("Invalid or expired refresh token"));
    }

    /**
     * Rejects blank refresh credentials at the HTTP validation boundary.
     */
    @Test
    @DisplayName("blank refresh token returns validation error")
    void rejectsBlankRefreshToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": " "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
