package lk.homefix.technician.web;

import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.technician.domain.TechnicianDocumentType;
import lk.homefix.technician.dto.TechnicianDocumentResponse;
import lk.homefix.technician.service.TechnicianDocumentService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Technician-only endpoint for uploading private verification documents.
 */
@RestController
@RequestMapping("/api/v1/technicians/me/documents")
@PreAuthorize("hasRole('TECHNICIAN')")
public class TechnicianDocumentController {

    private final TechnicianDocumentService technicianDocumentService;

    /**
     * Creates the document-upload controller.
     *
     * @param technicianDocumentService owner-scoped document upload operation
     */
    public TechnicianDocumentController(TechnicianDocumentService technicianDocumentService) {
        this.technicianDocumentService = technicianDocumentService;
    }

    /**
     * Uploads a verification document and returns metadata without its private storage key.
     *
     * @param principal validated JWT account principal
     * @param type document category
     * @param file multipart document bytes
     * @return uploaded document metadata with HTTP 201
     */
    @PostMapping(consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public TechnicianDocumentResponse uploadMe(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam("type") TechnicianDocumentType type,
            @RequestPart("file") MultipartFile file
    ) {
        return technicianDocumentService.uploadOwnDocument(principal.id(), type, file);
    }
}
