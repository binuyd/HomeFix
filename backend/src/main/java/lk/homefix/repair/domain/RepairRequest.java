package lk.homefix.repair.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lk.homefix.common.BaseEntity;
import java.util.UUID;

/**
 * Customer repair request addressed to a specific approved technician for a property.
 *
 * <p>Cross-module references ({@code customerId}, {@code propertyId}, {@code assetId},
 * {@code categoryId}, {@code technicianId}) are stored as UUIDs to preserve modular monolith
 * boundaries. All status changes must go through {@code RepairTransitionService}.</p>
 */
@Entity
@Table(name = "repair_request")
public class RepairRequest extends BaseEntity {

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "property_id", nullable = false, updatable = false)
    private UUID propertyId;

    @Column(name = "asset_id", updatable = false)
    private UUID assetId;

    @Column(name = "category_id", nullable = false, updatable = false)
    private UUID categoryId;

    @Column(name = "technician_id", nullable = false, updatable = false)
    private UUID technicianId;

    @Column(name = "title", nullable = false, length = 160)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private RepairStatus status = RepairStatus.SUBMITTED;

    @Column(name = "preferred_window", length = 160)
    private String preferredWindow;

    @Column(name = "is_warranty_claim", nullable = false, updatable = false)
    private boolean warrantyClaim;

    @Column(name = "warranty_claim_of_id", updatable = false)
    private UUID warrantyClaimOfId;

    @Column(name = "cancel_reason", columnDefinition = "TEXT")
    private String cancelReason;

    @Column(name = "decline_reason", columnDefinition = "TEXT")
    private String declineReason;

    /**
     * Creates an empty repair request for JPA.
     */
    protected RepairRequest() {
    }

    /**
     * Creates a new repair request in {@link RepairStatus#SUBMITTED} state.
     *
     * @param customerId owning customer account UUID
     * @param propertyId target property UUID
     * @param assetId optional asset UUID inside the property
     * @param categoryId requested service category UUID
     * @param technicianId target approved technician profile UUID
     * @param title short summary of the issue
     * @param description detailed problem description
     * @param preferredWindow optional customer-preferred visit window
     * @param warrantyClaim {@code true} when raised as a warranty claim against a closed job
     * @param warrantyClaimOfId original closed request UUID when {@code warrantyClaim} is {@code true}
     */
    public RepairRequest(
            UUID customerId,
            UUID propertyId,
            UUID assetId,
            UUID categoryId,
            UUID technicianId,
            String title,
            String description,
            String preferredWindow,
            boolean warrantyClaim,
            UUID warrantyClaimOfId
    ) {
        this.customerId = customerId;
        this.propertyId = propertyId;
        this.assetId = assetId;
        this.categoryId = categoryId;
        this.technicianId = technicianId;
        this.title = title;
        this.description = description;
        this.preferredWindow = preferredWindow;
        this.warrantyClaim = warrantyClaim;
        this.warrantyClaimOfId = warrantyClaimOfId;
        this.status = RepairStatus.SUBMITTED;
    }

    /** @return owning customer account UUID */
    public UUID getCustomerId() {
        return customerId;
    }

    /** @return target property UUID */
    public UUID getPropertyId() {
        return propertyId;
    }

    /** @return optional asset UUID */
    public UUID getAssetId() {
        return assetId;
    }

    /** @return requested service category UUID */
    public UUID getCategoryId() {
        return categoryId;
    }

    /** @return target technician profile UUID */
    public UUID getTechnicianId() {
        return technicianId;
    }

    /** @return short issue title */
    public String getTitle() {
        return title;
    }

    /** @return detailed issue description */
    public String getDescription() {
        return description;
    }

    /** @return current lifecycle status */
    public RepairStatus getStatus() {
        return status;
    }

    /**
     * Updates the lifecycle status; must only be called by {@code RepairTransitionService}.
     *
     * @param status validated next status
     */
    public void setStatus(RepairStatus status) {
        this.status = status;
    }

    /** @return optional customer-preferred visit window */
    public String getPreferredWindow() {
        return preferredWindow;
    }

    /** @return true if this request is a warranty claim for a previously closed job */
    public boolean isWarrantyClaim() {
        return warrantyClaim;
    }

    /** @return original closed repair request UUID if this is a warranty claim */
    public UUID getWarrantyClaimOfId() {
        return warrantyClaimOfId;
    }

    /** @return customer-provided cancellation reason, if cancelled */
    public String getCancelReason() {
        return cancelReason;
    }

    /**
     * Records the customer's cancellation reason.
     *
     * @param cancelReason non-blank cancellation reason
     */
    public void setCancelReason(String cancelReason) {
        this.cancelReason = cancelReason;
    }

    /** @return technician-provided decline reason, if declined */
    public String getDeclineReason() {
        return declineReason;
    }

    /**
     * Records the technician's decline reason.
     *
     * @param declineReason optional reason for declining
     */
    public void setDeclineReason(String declineReason) {
        this.declineReason = declineReason;
    }
}
