package lk.homefix.technician.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.homefix.common.BaseEntity;
import java.util.UUID;

/**
 * Declared base location and coverage radius for a technician profile.
 *
 * <p>Each area is a separate row so a technician can declare service in
 * several locations. Coordinates are approximate service-area centers, not
 * live technician locations.</p>
 */
@Entity
@Table(name = "technician_service_area")
public class TechnicianServiceArea extends BaseEntity {

    @Column(name = "technician_id", nullable = false, updatable = false)
    private UUID technicianId;

    @Column(name = "label", nullable = false, length = 100)
    private String label;

    @Column(name = "base_lat", nullable = false)
    private double baseLat;

    @Column(name = "base_lng", nullable = false)
    private double baseLng;

    @Column(name = "radius_km", nullable = false)
    private double radiusKm;

    /**
     * Creates an empty service area for JPA.
     */
    protected TechnicianServiceArea() {
    }

    /**
     * Creates one declared area for a technician profile.
     *
     * @param technicianId UUID of the owning technician profile
     * @param label human-readable area name
     * @param baseLat latitude of the declared service-area center
     * @param baseLng longitude of the declared service-area center
     * @param radiusKm coverage radius in kilometers
     */
    public TechnicianServiceArea(UUID technicianId, String label, double baseLat, double baseLng,
                                 double radiusKm) {
        this.technicianId = technicianId;
        this.label = label;
        this.baseLat = baseLat;
        this.baseLng = baseLng;
        this.radiusKm = radiusKm;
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
     * Returns the customer-facing service-area label.
     *
     * @return area label
     */
    public String getLabel() {
        return label;
    }

    /**
     * Changes the customer-facing service-area label.
     *
     * @param label new area label
     */
    public void setLabel(String label) {
        this.label = label;
    }

    /**
     * Returns the approximate latitude of the service-area center.
     *
     * @return latitude in degrees
     */
    public double getBaseLat() {
        return baseLat;
    }

    /**
     * Updates the approximate latitude of the service-area center.
     *
     * @param baseLat latitude in degrees
     */
    public void setBaseLat(double baseLat) {
        this.baseLat = baseLat;
    }

    /**
     * Returns the approximate longitude of the service-area center.
     *
     * @return longitude in degrees
     */
    public double getBaseLng() {
        return baseLng;
    }

    /**
     * Updates the approximate longitude of the service-area center.
     *
     * @param baseLng longitude in degrees
     */
    public void setBaseLng(double baseLng) {
        this.baseLng = baseLng;
    }

    /**
     * Returns the declared coverage radius.
     *
     * @return radius in kilometers
     */
    public double getRadiusKm() {
        return radiusKm;
    }

    /**
     * Updates the declared coverage radius.
     *
     * @param radiusKm radius in kilometers
     */
    public void setRadiusKm(double radiusKm) {
        this.radiusKm = radiusKm;
    }
}
