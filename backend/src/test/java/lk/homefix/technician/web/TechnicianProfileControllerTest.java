package lk.homefix.technician.web;

import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.dto.TechnicianProfileResponse;
import lk.homefix.technician.dto.UpsertTechnicianProfileRequest;
import lk.homefix.technician.service.TechnicianProfileService;
import lk.homefix.user.domain.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
 * Exercises the own-technician-profile HTTP contract and principal ownership binding.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianProfileControllerTest {

    @Mock
    private TechnicianProfileService technicianProfileService;

    private MockMvc mockMvc;
    private AuthenticatedUser principal;

    /**
     * Builds MVC with the actual principal resolver and shared API error handler.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TechnicianProfileController(technicianProfileService))
                .setControllerAdvice(new RestExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        principal = new AuthenticatedUser(
                UUID.fromString("f68a82bb-4198-48a4-bb55-07366b6cc205"),
                "tech@example.test",
                Role.TECHNICIAN
        );
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        principal,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_TECHNICIAN"))
                )
        );
    }

    /**
     * Clears the thread-local test authentication after each request scenario.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Returns profile data associated with the authenticated technician UUID.
     */
    @Test
    @DisplayName("GET technicians me returns the authenticated technician profile")
    void getsOwnProfile() throws Exception {
        when(technicianProfileService.getOwnProfile(principal.id())).thenReturn(
                new TechnicianProfileResponse(
                        UUID.fromString("620dcbf5-e59a-4901-b695-52b607df011a"),
                        "Nimal Repairs",
                        "AC specialist",
                        8,
                        VerificationStatus.PENDING,
                        null,
                        null
                )
        );

        mockMvc.perform(get("/api/v1/technicians/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Nimal Repairs"))
                .andExpect(jsonPath("$.verificationStatus").value("PENDING"));

        verify(technicianProfileService).getOwnProfile(principal.id());
    }

    /**
     * Saves profile fields for the JWT principal and rejects invalid display names.
     */
    @Test
    @DisplayName("PUT technicians me saves own profile and validates fields")
    void putsOwnProfileAndValidatesInput() throws Exception {
        when(technicianProfileService.saveOwnProfile(eq(principal.id()), any(UpsertTechnicianProfileRequest.class)))
                .thenReturn(new TechnicianProfileResponse(
                        UUID.fromString("620dcbf5-e59a-4901-b695-52b607df011a"),
                        "Nimal Repairs",
                        "AC specialist",
                        8,
                        VerificationStatus.PENDING,
                        null,
                        null
                ));

        mockMvc.perform(put("/api/v1/technicians/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"Nimal Repairs","bio":"AC specialist","experienceYears":8}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Nimal Repairs"))
                .andExpect(jsonPath("$.verificationStatus").value("PENDING"));

        mockMvc.perform(put("/api/v1/technicians/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":" ","bio":"","experienceYears":-1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
