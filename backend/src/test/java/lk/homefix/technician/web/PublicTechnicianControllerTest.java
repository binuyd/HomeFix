package lk.homefix.technician.web;

import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.technician.dto.PublicTechnicianResponse;
import lk.homefix.technician.service.PublicTechnicianService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises the public-safe technician profile endpoint and redaction contract.
 */
@ExtendWith(MockitoExtension.class)
class PublicTechnicianControllerTest {

    @Mock
    private PublicTechnicianService publicTechnicianService;

    private MockMvc mockMvc;

    /**
     * Builds standalone MVC with the shared API error handler.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new PublicTechnicianController(publicTechnicianService))
                .setControllerAdvice(new RestExceptionHandler())
                .build();
    }

    /**
     * Returns the safe profile fields and confirms sensitive fields are absent.
     */
    @Test
    @DisplayName("GET technician profile omits coordinates and verification documents")
    void returnsRedactedProfile() throws Exception {
        UUID technicianId = UUID.fromString("314cb441-cf20-42c9-af1e-2541cbc92789");
        when(publicTechnicianService.getApprovedProfile(technicianId)).thenReturn(
                new PublicTechnicianResponse(
                        technicianId,
                        "Nimal Repairs",
                        "AC specialist",
                        8,
                        true
                )
        );

        mockMvc.perform(get("/api/v1/technicians/" + technicianId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Nimal Repairs"))
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.baseLat").doesNotExist())
                .andExpect(jsonPath("$.baseLng").doesNotExist())
                .andExpect(jsonPath("$.storageKey").doesNotExist())
                .andExpect(jsonPath("$.userId").doesNotExist());

        verify(publicTechnicianService).getApprovedProfile(technicianId);
    }
}
