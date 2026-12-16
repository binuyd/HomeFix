package lk.homefix.technician.web;

import lk.homefix.technician.dto.AdminTechnicianDocumentResponse;
import lk.homefix.technician.service.TechnicianDocumentAdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;

/**
 * Admin-only endpoint for reviewing technician verification documents.
 */
@RestController
@RequestMapping("/api/v1/admin/technicians/{technicianId}/documents")
@PreAuthorize("hasRole('ADMIN')")
public class TechnicianAdminDocumentController {

    private final TechnicianDocumentAdminService technicianDocumentAdminService;

    /**
     * Creates the admin document controller.
     *
     * @param technicianDocumentAdminService administrator document access operation
     */
    public TechnicianAdminDocumentController(
            TechnicianDocumentAdminService technicianDocumentAdminService
    ) {
        this.technicianDocumentAdminService = technicianDocumentAdminService;
    }

    /**
     * Returns a profile's verification documents with short-lived download URLs.
     *
     * @param technicianId technician profile UUID
     * @return admin-only document summaries and temporary URLs
     */
    @GetMapping
    public List<AdminTechnicianDocumentResponse> listDocuments(
            @PathVariable("technicianId") UUID technicianId
    ) {
        return technicianDocumentAdminService.listDocuments(technicianId);
    }
}
