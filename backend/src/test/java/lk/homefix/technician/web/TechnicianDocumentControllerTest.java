package lk.homefix.technician.web;

import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.technician.domain.TechnicianDocumentStatus;
import lk.homefix.technician.domain.TechnicianDocumentType;
import lk.homefix.technician.dto.TechnicianDocumentResponse;
import lk.homefix.technician.service.TechnicianDocumentService;
import lk.homefix.user.domain.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises the technician verification-document upload HTTP contract.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianDocumentControllerTest {

    @Mock
    private TechnicianDocumentService technicianDocumentService;

    private MockMvc mockMvc;
    private AuthenticatedUser principal;

    /**
     * Builds MVC with the principal resolver and shared API error advice.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TechnicianDocumentController(technicianDocumentService))
                .setControllerAdvice(new RestExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        principal = new AuthenticatedUser(
                UUID.fromString("f19b2ba7-7f27-4ae3-9cae-504e3de86d3b"),
                "documents@example.test",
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
     * Accepts a multipart document and returns safe metadata without a storage key.
     */
    @Test
    @DisplayName("POST technician document returns 201 and omits private storage key")
    void uploadsDocumentWithoutExposingStorageKey() throws Exception {
        when(technicianDocumentService.uploadOwnDocument(
                eq(principal.id()),
                eq(TechnicianDocumentType.NIC),
                any()
        )).thenReturn(new TechnicianDocumentResponse(
                UUID.fromString("0db9d38f-bf98-4a2c-8eb3-8dba8d453411"),
                TechnicianDocumentType.NIC,
                TechnicianDocumentStatus.PENDING
        ));
        MockMultipartFile file = new MockMultipartFile(
                "file", "identity.pdf", "application/pdf", new byte[] {1, 2, 3}
        );

        mockMvc.perform(multipart("/api/v1/technicians/me/documents")
                        .file(file)
                        .param("type", "NIC"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("NIC"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.storageKey").doesNotExist());

        verify(technicianDocumentService).uploadOwnDocument(
                eq(principal.id()),
                eq(TechnicianDocumentType.NIC),
                any()
        );
    }
}
