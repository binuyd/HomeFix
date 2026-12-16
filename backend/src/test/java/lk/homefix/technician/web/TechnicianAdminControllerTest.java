package lk.homefix.technician.web;

import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.dto.AdminTechnicianResponse;
import lk.homefix.technician.service.TechnicianAdminService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises the admin technician-list endpoint contract.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianAdminControllerTest {

    @Mock
    private TechnicianAdminService technicianAdminService;

    private MockMvc mockMvc;

    /**
     * Builds standalone MVC with the shared API error handler.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TechnicianAdminController(technicianAdminService))
                .setControllerAdvice(new RestExceptionHandler())
                .build();
    }

    /**
     * Passes the requested status filter through and returns matching profiles.
     */
    @Test
    @DisplayName("GET admin technicians filters by status")
    void listsTechniciansByStatus() throws Exception {
        when(technicianAdminService.listTechnicians(VerificationStatus.PENDING)).thenReturn(List.of(
                new AdminTechnicianResponse(
                        UUID.fromString("d4c5fe2f-d2a4-4458-9e9b-a7085179c949"),
                        "Nimal Repairs",
                        "AC specialist",
                        8,
                        VerificationStatus.PENDING,
                        null,
                        null
                )
        ));

        mockMvc.perform(get("/api/v1/admin/technicians").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].displayName").value("Nimal Repairs"))
                .andExpect(jsonPath("$[0].verificationStatus").value("PENDING"))
                .andExpect(jsonPath("$[0].baseLat").doesNotExist())
                .andExpect(jsonPath("$[0].storageKey").doesNotExist());

        verify(technicianAdminService).listTechnicians(VerificationStatus.PENDING);
    }

    /**
     * Allows administrators to request an unfiltered technician list.
     */
    @Test
    @DisplayName("GET admin technicians without status requests all profiles")
    void listsAllTechniciansWhenFilterIsMissing() throws Exception {
        when(technicianAdminService.listTechnicians(null)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/admin/technicians"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(technicianAdminService).listTechnicians(null);
    }
}
