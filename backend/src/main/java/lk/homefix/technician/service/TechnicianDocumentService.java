package lk.homefix.technician.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.storage.service.StorageException;
import lk.homefix.storage.service.StorageService;
import lk.homefix.storage.service.UploadCategory;
import lk.homefix.technician.domain.TechnicianDocument;
import lk.homefix.technician.domain.TechnicianDocumentType;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.dto.TechnicianDocumentResponse;
import lk.homefix.technician.repo.TechnicianDocumentRepository;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

/**
 * Stores technician verification documents and their private metadata.
 */
@Service
@PreAuthorize("hasRole('TECHNICIAN')")
public class TechnicianDocumentService {

    private static final String STORAGE_DIRECTORY = "technician-documents";

    private final TechnicianProfileRepository technicianProfileRepository;
    private final TechnicianDocumentRepository technicianDocumentRepository;
    private final StorageService storageService;

    /**
     * Creates document operations with profile, metadata and object-storage ports.
     *
     * @param technicianProfileRepository resolves the profile owned by the caller
     * @param technicianDocumentRepository persists private document metadata
     * @param storageService stores validated file content under a generated key
     */
    public TechnicianDocumentService(
            TechnicianProfileRepository technicianProfileRepository,
            TechnicianDocumentRepository technicianDocumentRepository,
            StorageService storageService
    ) {
        this.technicianProfileRepository = technicianProfileRepository;
        this.technicianDocumentRepository = technicianDocumentRepository;
        this.storageService = storageService;
    }

    /**
     * Uploads a verification document for the authenticated technician.
     *
     * <p>The shared storage service enforces the 5 MB and media-type allowlist.
     * Only the generated storage key is persisted, and the API response excludes it.</p>
     *
     * @param userId account UUID from the validated JWT principal
     * @param type verification document category
     * @param file multipart document content
     * @return safe metadata for the new pending document
     * @throws NotFoundException if the technician profile has not been created
     * @throws StorageException if storage fails or the upload stream cannot be read
     */
    @Transactional
    public TechnicianDocumentResponse uploadOwnDocument(
            UUID userId,
            TechnicianDocumentType type,
            MultipartFile file
    ) {
        TechnicianProfile profile = technicianProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Technician profile was not found"));

        String storageKey = null;
        try (InputStream content = file.getInputStream()) {
            storageKey = storageService.upload(
                    STORAGE_DIRECTORY,
                    UploadCategory.DOCUMENT,
                    content,
                    file.getSize(),
                    file.getContentType()
            );
        } catch (IOException exception) {
            // An input stream can fail while closing after storage accepted the bytes.
            if (storageKey != null) {
                deleteUploadedObjectAfterFailure(storageKey, exception);
            }
            throw new StorageException("Could not read technician verification document", exception);
        }

        TechnicianDocument document = new TechnicianDocument(profile.getId(), type, storageKey);
        try {
            return TechnicianDocumentResponse.from(technicianDocumentRepository.saveAndFlush(document));
        } catch (RuntimeException exception) {
            // Compensate for the external object write if the metadata transaction cannot persist.
            deleteUploadedObjectAfterFailure(storageKey, exception);
            throw exception;
        }
    }

    private void deleteUploadedObjectAfterFailure(String storageKey, Throwable originalFailure) {
        try {
            storageService.delete(storageKey);
        } catch (RuntimeException cleanupFailure) {
            originalFailure.addSuppressed(cleanupFailure);
        }
    }
}
