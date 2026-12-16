package lk.homefix.technician.web;

import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.technician.dto.TechnicianAvailabilityResponse;
import lk.homefix.technician.dto.UpsertTechnicianAvailabilityRequest;
import lk.homefix.technician.service.TechnicianAvailabilityService;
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
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises weekly availability HTTP validation and principal binding.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianAvailabilityControllerTest {

    @Mock
    private TechnicianAvailabilityService technicianAvailabilityService;

    private MockMvc mockMvc;
    private AuthenticatedUser principal;

    /**
     * Builds MVC with the authenticated-principal resolver and shared error advice.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TechnicianAvailabilityController(technicianAvailabilityService))
                .setControllerAdvice(new RestExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        principal = new AuthenticatedUser(
                UUID.fromString("d25af81a-e492-48ba-bf3b-14e9d91691aa"),
                "availability@example.test",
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
     * Clears thread-local test authentication after each request scenario.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Replaces the caller's schedule and validates each time range at the HTTP boundary.
     */
    @Test
    @DisplayName("PUT availability saves valid windows and rejects invalid time ranges")
    void replacesScheduleAndValidatesTimes() throws Exception {
        when(technicianAvailabilityService.replaceOwnAvailability(
                eq(principal.id()),
                any(UpsertTechnicianAvailabilityRequest.class)
        )).thenReturn(List.of(new TechnicianAvailabilityResponse(
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(17, 0)
        )));

        mockMvc.perform(put("/api/v1/technicians/me/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"windows":[{"dayOfWeek":"MONDAY","startTime":"09:00","endTime":"17:00"}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].dayOfWeek").value("MONDAY"));

        mockMvc.perform(put("/api/v1/technicians/me/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"windows":[{"dayOfWeek":"MONDAY","startTime":"17:00","endTime":"09:00"}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verify(technicianAvailabilityService).replaceOwnAvailability(
                eq(principal.id()),
                any(UpsertTechnicianAvailabilityRequest.class)
        );
    }
}
