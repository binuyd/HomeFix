package lk.homefix.user.web;

import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.user.domain.Role;
import lk.homefix.user.dto.UpdateUserRequest;
import lk.homefix.user.dto.UserResponse;
import lk.homefix.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises own-profile HTTP contracts and principal-to-service ownership binding.
 */
@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    private MockMvc mockMvc;
    private AuthenticatedUser principal;

    /**
     * Builds MVC with the real principal argument resolver and shared error advice.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new UserController(userService))
                .setControllerAdvice(new RestExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        principal = new AuthenticatedUser(
                UUID.fromString("f5a3c2dc-31be-4fdd-9d08-79ef151d4a21"),
                "profile@example.test",
                Role.CUSTOMER
        );
        SecurityContextHolder.getContext().setAuthentication(authentication());
    }

    /**
     * Prevents the manually installed test authentication from leaking to later tests.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Returns the profile belonging to the JWT principal.
     */
    @Test
    @DisplayName("GET users me returns JWT principal profile")
    void getsOwnProfile() throws Exception {
        when(userService.getProfile(principal.id())).thenReturn(new UserResponse(
                principal.id(),
                principal.email(),
                "Profile User",
                "+94771111111",
                Role.CUSTOMER
        ));

        mockMvc.perform(get("/api/v1/users/me")
                        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(principal.id().toString()))
                .andExpect(jsonPath("$.email").value(principal.email()))
                .andExpect(jsonPath("$.fullName").value("Profile User"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        verify(userService).getProfile(principal.id());
    }

    /**
     * Updates editable fields for the JWT principal and rejects invalid input.
     */
    @Test
    @DisplayName("PUT users me updates own profile and validates input")
    void updatesOwnProfile() throws Exception {
        when(userService.updateProfile(eq(principal.id()), any(UpdateUserRequest.class)))
                .thenReturn(new UserResponse(
                        principal.id(),
                        principal.email(),
                        "Updated Name",
                        "+94771111111",
                        Role.CUSTOMER
                ));

        mockMvc.perform(put("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Updated Name",
                                  "phone": "+94771111111"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Name"))
                .andExpect(jsonPath("$.phone").value("+94771111111"));

        mockMvc.perform(put("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "",
                                  "phone": "bad phone!"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    private UsernamePasswordAuthenticationToken authentication() {
        return new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
        );
    }
}
