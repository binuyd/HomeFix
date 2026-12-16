package lk.homefix.technician.dto;

import lk.homefix.technician.domain.TechnicianServiceArea;
import java.util.UUID;

/**
 * Service-area representation returned only to its authenticated owner.
 *
 * <p>Coordinates are included so the technician can edit their own map pins;
 * public and cross-user profile responses must use redacted DTOs.</p>
 *
 * @param id service-area UUID
 * @param label human-readable location label
 * @param baseLat declared area-center latitude
 * @param baseLng declared area-center longitude
 * @param radiusKm declared coverage radius in kilometers
 */
public record TechnicianServiceAreaResponse(
        UUID id,
        String label,
        double baseLat,
        double baseLng,
        double radiusKm
) {

    /**
     * Maps a persisted area for the technician who owns it.
     *
     * @param serviceArea persisted service-area row
     * @return owner-only service-area representation
     */
    public static TechnicianServiceAreaResponse from(TechnicianServiceArea serviceArea) {
        return new TechnicianServiceAreaResponse(
                serviceArea.getId(),
                serviceArea.getLabel(),
                serviceArea.getBaseLat(),
                serviceArea.getBaseLng(),
                serviceArea.getRadiusKm()
        );
    }
}
