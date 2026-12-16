package lk.homefix.technician.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.storage.service.StorageService;
import lk.homefix.technician.domain.TechnicianDocument;
import lk.homefix.technician.dto.AdminTechnicianDocumentResponse;
import lk.homefix.technician.repo.TechnicianDocumentRepository;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Administrator-only access to private technician verification documents.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
public class TechnicianDocumentAdminService {

    private static final Duration DOWNLOAD_URL_TTL = Duration.ofMinutes(10);

    private final TechnicianProfileRepository technicianProfileRepository;
    private final TechnicianDocumentRepository technicianDocumentRepository;
    private final StorageService storageService;

    /**
     * Creates admin document access with profile, metadata and storage ports.
     *
     * @param technicianProfileRepository verifies that the requested profile exists
     * @param technicianDocumentRepository loads the profile's document records
     * @param storageService creates private presigned document URLs
     */
    public TechnicianDocumentAdminService(
            TechnicianProfileRepository technicianProfileRepository,
            TechnicianDocumentRepository technicianDocumentRepository,
            StorageService storageService
    ) {
        this.technicianProfileRepository = technicianProfileRepository;
        this.technicianDocumentRepository = technicianDocumentRepository;
        this.storageService = storageService;
    }

    /**
     * Returns a technician's verification documents with temporary download URLs.
     *
     * @param technicianId technician profile UUID
     * @return newest-first document metadata and URLs valid for ten minutes
     * @throws NotFoundException if the technician profile does not exist
     */
    @Transactional(readOnly = true)
    public List<AdminTechnicianDocumentResponse> listDocuments(UUID technicianId) {
        technicianProfileRepository.findById(technicianId)
                .orElseThrow(() -> new NotFoundException("Technician profile was not found"));

        Instant expiry = Instant.now().plus(DOWNLOAD_URL_TTL);
        return technicianDocumentRepository
                .findAllByTechnicianIdOrderByCreatedAtDesc(technicianId)
                .stream()
                .map(document -> toResponse(document, expiry))
                .toList();
    }

    private AdminTechnicianDocumentResponse toResponse(TechnicianDocument document, Instant expiry) {
        // Keep URL lifetime short because possession of a presigned URL grants temporary read access.
        return new AdminTechnicianDocumentResponse(
                document.getId(),
                document.getType(),
                document.getStatus(),
                storageService.getUrl(document.getStorageKey(), DOWNLOAD_URL_TTL),
                expiry
        );
    }
}
