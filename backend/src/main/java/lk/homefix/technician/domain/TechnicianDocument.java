package lk.homefix.technician.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lk.homefix.common.BaseEntity;
import java.util.UUID;

/**
 * Private object-storage reference for one technician verification document.
 *
 * <p>The storage key is an internal reference, not a public URL. Access to the
 * stored document is restricted to technician-owner and administrator flows.</p>
 */
@Entity
@Table(name = "technician_document")
public class TechnicianDocument extends BaseEntity {

    @Column(name = "technician_id", nullable = false, updatable = false)
    private UUID technicianId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 32, updatable = false)
    private TechnicianDocumentType type;

    @Column(name = "storage_key", nullable = false, unique = true, length = 1024, updatable = false)
    private String storageKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private TechnicianDocumentStatus status = TechnicianDocumentStatus.PENDING;

    /**
     * Creates an empty technician document reference for JPA.
     */
    protected TechnicianDocument() {
    }

    /**
     * Creates a pending verification document record for a technician profile.
     *
     * @param technicianId UUID of the owning technician profile
     * @param type verification document category
     * @param storageKey private key returned by the configured storage service
     */
    public TechnicianDocument(UUID technicianId, TechnicianDocumentType type, String storageKey) {
        this.technicianId = technicianId;
        this.type = type;
        this.storageKey = storageKey;
        this.status = TechnicianDocumentStatus.PENDING;
    }

    /**
     * Returns the owning technician profile UUID.
     *
     * @return technician profile UUID
     */
    public UUID getTechnicianId() {
        return technicianId;
    }

    /**
     * Returns this document's verification category.
     *
     * @return document type
     */
    public TechnicianDocumentType getType() {
        return type;
    }

    /**
     * Returns the private storage key for use by authorized storage operations.
     *
     * @return internal storage key; never expose directly in public API responses
     */
    public String getStorageKey() {
        return storageKey;
    }

    /**
     * Returns the administrator's review status for this document.
     *
     * @return document review status
     */
    public TechnicianDocumentStatus getStatus() {
        return status;
    }

    /**
     * Updates the document's review status.
     *
     * @param status new administrator review status
     */
    public void setStatus(TechnicianDocumentStatus status) {
        this.status = status;
    }
}
