package lk.homefix.repair.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lk.homefix.common.BaseEntity;
import java.util.UUID;

/**
 * Photo evidence attached to a {@link RepairRequest} ({@code REQUEST}, {@code BEFORE}, or {@code AFTER}).
 *
 * <p>Only the randomized storage key is persisted; signed download URLs are generated on demand.</p>
 */
@Entity
@Table(name = "repair_photo")
public class RepairPhoto extends BaseEntity {

    @Column(name = "repair_request_id", nullable = false, updatable = false)
    private UUID repairRequestId;

    @Column(name = "storage_key", nullable = false, updatable = false, length = 255)
    private String storageKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, updatable = false, length = 16)
    private RepairPhotoKind kind;

    @Column(name = "uploaded_by", nullable = false, updatable = false)
    private UUID uploadedBy;

    /**
     * Creates an empty photo record for JPA.
     */
    protected RepairPhoto() {
    }

    /**
     * Creates a photo record linked to a repair request.
     *
     * @param repairRequestId owning repair request UUID
     * @param storageKey randomized storage key returned by {@code StorageService}
     * @param kind stage classification ({@code REQUEST}, {@code BEFORE}, or {@code AFTER})
     * @param uploadedBy UUID of the user who uploaded the photo
     */
    public RepairPhoto(UUID repairRequestId, String storageKey, RepairPhotoKind kind, UUID uploadedBy) {
        this.repairRequestId = repairRequestId;
        this.storageKey = storageKey;
        this.kind = kind;
        this.uploadedBy = uploadedBy;
    }

    /** @return linked repair request UUID */
    public UUID getRepairRequestId() {
        return repairRequestId;
    }

    /** @return randomized storage key */
    public String getStorageKey() {
        return storageKey;
    }

    /** @return photo stage classification */
    public RepairPhotoKind getKind() {
        return kind;
    }

    /** @return uploader account UUID */
    public UUID getUploadedBy() {
        return uploadedBy;
    }
}
