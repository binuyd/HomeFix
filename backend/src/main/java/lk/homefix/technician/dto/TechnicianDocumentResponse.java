package lk.homefix.technician.dto;

import lk.homefix.technician.domain.TechnicianDocument;
import lk.homefix.technician.domain.TechnicianDocumentStatus;
import lk.homefix.technician.domain.TechnicianDocumentType;
import java.util.UUID;

/**
 * Safe metadata returned after a technician uploads a verification document.
 *
 * <p>The private storage key is intentionally excluded; documents are retrieved
 * through authorized, short-lived storage URLs.</p>
 *
 * @param id document record UUID
 * @param type verification document category
 * @param status administrator review status
 */
public record TechnicianDocumentResponse(
        UUID id,
        TechnicianDocumentType type,
        TechnicianDocumentStatus status
) {

    /**
     * Maps a persisted document record without exposing its storage key.
     *
     * @param document persisted technician document
     * @return safe document metadata
     */
    public static TechnicianDocumentResponse from(TechnicianDocument document) {
        return new TechnicianDocumentResponse(
                document.getId(),
                document.getType(),
                document.getStatus()
        );
    }
}
