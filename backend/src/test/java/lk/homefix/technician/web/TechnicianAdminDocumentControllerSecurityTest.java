package lk.homefix.technician.web;

import lk.homefix.auth.service.JwtService;
import lk.homefix.config.MethodSecurityConfig;
import lk.homefix.technician.service.TechnicianDocumentAdminService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies technician verification documents cannot be read by customer accounts.
 */
@WebMvcTest(TechnicianAdminDocumentController.class)
@Import(MethodSecurityConfig.class)
class TechnicianAdminDocumentControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TechnicianDocumentAdminService technicianDocumentAdminService;

    @MockBean
    private JwtService jwtService;

    /**
     * Rejects a customer before document lookup or URL signing can occur.
     */
    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("customer receives 403 for admin technician documents")
    void deniesCustomerAccess() throws Exception {
        mockMvc.perform(get("/api/v1/admin/technicians/"
                        + UUID.fromString("f1cb78aa-eafe-42f3-9203-2eb594b26e13")
                        + "/documents"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(technicianDocumentAdminService);
    }

    /**
     * Allows an administrator to reach the document listing operation.
     */
    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("admin can access technician document listing")
    void allowsAdminAccess() throws Exception {
        UUID technicianId = UUID.fromString("f1cb78aa-eafe-42f3-9203-2eb594b26e13");
        when(technicianDocumentAdminService.listDocuments(technicianId)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/admin/technicians/" + technicianId + "/documents"))
                .andExpect(status().isOk());
    }
}
