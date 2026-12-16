package lk.homefix.technician.web;

import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.dto.AdminTechnicianResponse;
import lk.homefix.technician.dto.RejectTechnicianRequest;
import lk.homefix.technician.service.TechnicianVerificationService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises administrator technician-verification action routes and rejection validation.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianVerificationControllerTest {

    @Mock
    private TechnicianVerificationService technicianVerificationService;

    private MockMvc mockMvc;

    /**
     * Builds standalone MVC with the shared API error handler.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TechnicianVerificationController(technicianVerificationService))
                .setControllerAdvice(new RestExceptionHandler())
                .build();
    }

    /**
     * Routes approval and suspension actions to the requested technician profile.
     */
    @Test
    @DisplayName("approve and suspend routes return updated verification status")
    void approvesAndSuspendsTechnician() throws Exception {
        UUID technicianId = technicianId();
        when(technicianVerificationService.approve(technicianId))
                .thenReturn(profile(technicianId, VerificationStatus.APPROVED));
        when(technicianVerificationService.suspend(technicianId))
                .thenReturn(profile(technicianId, VerificationStatus.SUSPENDED));

        mockMvc.perform(post(path(technicianId, "approve")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("APPROVED"));
        mockMvc.perform(post(path(technicianId, "suspend")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("SUSPENDED"));

        verify(technicianVerificationService).approve(technicianId);
        verify(technicianVerificationService).suspend(technicianId);
    }

    /**
     * Requires a nonblank reason before routing a rejection decision.
     */
    @Test
    @DisplayName("reject route validates and forwards the required reason")
    void rejectsWithRequiredReason() throws Exception {
        UUID technicianId = technicianId();
        when(technicianVerificationService.reject(eq(technicianId), any(RejectTechnicianRequest.class)))
                .thenReturn(profile(technicianId, VerificationStatus.REJECTED));

        mockMvc.perform(post(path(technicianId, "reject"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"Insufficient qualification evidence"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("REJECTED"));

        mockMvc.perform(post(path(technicianId, "reject"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verify(technicianVerificationService).reject(
                technicianId,
                new RejectTechnicianRequest("Insufficient qualification evidence")
        );
    }

    private UUID technicianId() {
        return UUID.fromString("d7f61ebf-d2e9-48a9-995f-4f2a48a74984");
    }

    private String path(UUID id, String action) {
        return "/api/v1/admin/technicians/" + id + "/" + action;
    }

    private AdminTechnicianResponse profile(UUID id, VerificationStatus status) {
        return new AdminTechnicianResponse(
                id,
                "Nimal Repairs",
                "AC specialist",
                8,
                status,
                status == VerificationStatus.REJECTED ? "Insufficient qualification evidence" : null,
                status == VerificationStatus.APPROVED ? java.time.Instant.now() : null
        );
    }
}
