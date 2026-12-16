package lk.homefix.asset.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.homefix.common.BaseEntity;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Household asset recorded against a customer property.
 *
 * <p>The property is represented by its UUID so the asset module does not depend
 * on the property module's JPA entity.</p>
 */
@Entity
@Table(name = "asset")
public class Asset extends BaseEntity {

    @Column(name = "property_id", nullable = false, updatable = false)
    private UUID propertyId;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "category", nullable = false, length = 100)
    private String category;

    @Column(name = "brand", length = 120)
    private String brand;

    @Column(name = "model", length = 120)
    private String model;

    @Column(name = "install_date")
    private LocalDate installDate;

    @Column(name = "warranty_expiry_date")
    private LocalDate warrantyExpiryDate;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    /**
     * Creates an empty asset for JPA.
     */
    protected Asset() {
    }

    /**
     * Creates an asset associated with a property UUID.
     *
     * @param propertyId UUID of the owning property
     * @param name customer-provided asset label
     * @param category asset category such as AC, water heater, or pump
     * @param brand manufacturer name, when known
     * @param model model name or number, when known
     * @param installDate installation date, when known
     * @param warrantyExpiryDate warranty expiry date, or null when unknown or not applicable
     * @param notes optional owner notes
     */
    public Asset(
            UUID propertyId,
            String name,
            String category,
            String brand,
            String model,
            LocalDate installDate,
            LocalDate warrantyExpiryDate,
            String notes
    ) {
        this.propertyId = propertyId;
        this.name = name;
        this.category = category;
        this.brand = brand;
        this.model = model;
        this.installDate = installDate;
        this.warrantyExpiryDate = warrantyExpiryDate;
        this.notes = notes;
    }

    /**
     * Returns the UUID of the property containing this asset.
     *
     * @return owning property UUID
     */
    public UUID getPropertyId() {
        return propertyId;
    }

    /**
     * Returns the customer-provided asset label.
     *
     * @return asset name
     */
    public String getName() {
        return name;
    }

    /**
     * Updates the asset label.
     *
     * @param name new asset name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Returns the asset category.
     *
     * @return category name
     */
    public String getCategory() {
        return category;
    }

    /**
     * Updates the asset category.
     *
     * @param category new category name
     */
    public void setCategory(String category) {
        this.category = category;
    }

    /**
     * Returns the manufacturer name when known.
     *
     * @return brand, or null when not recorded
     */
    public String getBrand() {
        return brand;
    }

    /**
     * Updates the manufacturer name.
     *
     * @param brand new brand, or null to clear it
     */
    public void setBrand(String brand) {
        this.brand = brand;
    }

    /**
     * Returns the model name or number when known.
     *
     * @return model, or null when not recorded
     */
    public String getModel() {
        return model;
    }

    /**
     * Updates the model name or number.
     *
     * @param model new model, or null to clear it
     */
    public void setModel(String model) {
        this.model = model;
    }

    /**
     * Returns the asset installation date when known.
     *
     * @return installation date, or null when not recorded
     */
    public LocalDate getInstallDate() {
        return installDate;
    }

    /**
     * Updates the asset installation date.
     *
     * @param installDate new installation date, or null to clear it
     */
    public void setInstallDate(LocalDate installDate) {
        this.installDate = installDate;
    }

    /**
     * Returns the warranty expiry date when known.
     *
     * @return warranty expiry date, or null when unknown or not applicable
     */
    public LocalDate getWarrantyExpiryDate() {
        return warrantyExpiryDate;
    }

    /**
     * Updates or clears the warranty expiry date.
     *
     * @param warrantyExpiryDate warranty expiry date, or null when unknown or not applicable
     */
    public void setWarrantyExpiryDate(LocalDate warrantyExpiryDate) {
        this.warrantyExpiryDate = warrantyExpiryDate;
    }

    /**
     * Returns optional notes supplied by the property owner.
     *
     * @return notes, or null when not provided
     */
    public String getNotes() {
        return notes;
    }

    /**
     * Updates or clears optional owner notes.
     *
     * @param notes new notes, or null to clear them
     */
    public void setNotes(String notes) {
        this.notes = notes;
    }
}
