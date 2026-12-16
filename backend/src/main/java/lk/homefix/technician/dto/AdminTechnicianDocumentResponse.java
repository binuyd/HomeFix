package lk.homefix.technician.dto;

import lk.homefix.technician.domain.TechnicianDocumentStatus;
import lk.homefix.technician.domain.TechnicianDocumentType;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;

/**
 * Administrator document metadata with a short-lived private download URL.
 *
 * @param id document record UUID
 * @param type verification document category
 * @param status administrator review status
 * @param downloadUrl temporary presigned URL for the stored document
 * @param urlExpiresAt expiry instant for the temporary URL
 */
public record AdminTechnicianDocumentResponse(
        UUID id,
        TechnicianDocumentType type,
        TechnicianDocumentStatus status,
        URI downloadUrl,
        Instant urlExpiresAt
) {
}
