package lk.homefix.property.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.homefix.common.BaseEntity;
import java.util.UUID;

/**
 * Customer-owned property and its selected location for HomeFix service searches.
 *
 * <p>The owner is stored as a UUID rather than a JPA association so the property
 * module does not depend on the user module's entity.</p>
 */
@Entity
@Table(name = "property")
public class Property extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "address_line", nullable = false, length = 255)
    private String addressLine;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "district", nullable = false, length = 100)
    private String district;

    @Column(name = "latitude", nullable = false)
    private double latitude;

    @Column(name = "longitude", nullable = false)
    private double longitude;

    @Column(name = "property_type", nullable = false, length = 50)
    private String propertyType;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    /**
     * Creates an empty property for JPA.
     */
    protected Property() {
    }

    /**
     * Creates a property for an owner at the selected coordinates.
     *
     * @param ownerId UUID of the owning customer account
     * @param name customer-provided property label
     * @param addressLine street address or address line
     * @param city city or town name
     * @param district district name
     * @param latitude selected map-pin latitude
     * @param longitude selected map-pin longitude
     * @param propertyType property type label
     * @param notes optional owner notes
     */
    public Property(
            UUID ownerId,
            String name,
            String addressLine,
            String city,
            String district,
            double latitude,
            double longitude,
            String propertyType,
            String notes
    ) {
        this.ownerId = ownerId;
        this.name = name;
        this.addressLine = addressLine;
        this.city = city;
        this.district = district;
        this.latitude = latitude;
        this.longitude = longitude;
        this.propertyType = propertyType;
        this.notes = notes;
    }

    /**
     * Returns the owning customer account UUID.
     *
     * @return property owner UUID
     */
    public UUID getOwnerId() {
        return ownerId;
    }

    /**
     * Returns the customer-provided property label.
     *
     * @return property name
     */
    public String getName() {
        return name;
    }

    /**
     * Updates the property label.
     *
     * @param name new property name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Returns the property's address line.
     *
     * @return street address or address line
     */
    public String getAddressLine() {
        return addressLine;
    }

    /**
     * Updates the property's address line.
     *
     * @param addressLine new address line
     */
    public void setAddressLine(String addressLine) {
        this.addressLine = addressLine;
    }

    /**
     * Returns the property's city or town.
     *
     * @return city name
     */
    public String getCity() {
        return city;
    }

    /**
     * Updates the property's city or town.
     *
     * @param city new city name
     */
    public void setCity(String city) {
        this.city = city;
    }

    /**
     * Returns the property's district.
     *
     * @return district name
     */
    public String getDistrict() {
        return district;
    }

    /**
     * Updates the property's district.
     *
     * @param district new district name
     */
    public void setDistrict(String district) {
        this.district = district;
    }

    /**
     * Returns the selected property latitude.
     *
     * @return latitude in degrees
     */
    public double getLatitude() {
        return latitude;
    }

    /**
     * Updates the selected property latitude.
     *
     * @param latitude latitude in degrees
     */
    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    /**
     * Returns the selected property longitude.
     *
     * @return longitude in degrees
     */
    public double getLongitude() {
        return longitude;
    }

    /**
     * Updates the selected property longitude.
     *
     * @param longitude longitude in degrees
     */
    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    /**
     * Returns the property's type label.
     *
     * @return property type
     */
    public String getPropertyType() {
        return propertyType;
    }

    /**
     * Updates the property's type label.
     *
     * @param propertyType new property type
     */
    public void setPropertyType(String propertyType) {
        this.propertyType = propertyType;
    }

    /**
     * Returns optional notes supplied by the owner.
     *
     * @return notes, or null when not provided
     */
    public String getNotes() {
        return notes;
    }

    /**
     * Updates or clears the optional owner notes.
     *
     * @param notes new notes, or null to clear them
     */
    public void setNotes(String notes) {
        this.notes = notes;
    }
}
