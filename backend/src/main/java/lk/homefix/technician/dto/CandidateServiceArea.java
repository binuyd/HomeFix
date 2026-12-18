package lk.homefix.technician.dto;

import lk.homefix.technician.domain.TechnicianServiceArea;
import java.util.UUID;

/**
 * Service-area candidate returned by bounding-box pre-filtering for technician search.
 *
 * @param technicianId owning technician profile UUID
 * @param label customer-facing service-area label
 * @param baseLat approximate latitude of the service-area center
 * @param baseLng approximate longitude of the service-area center
 * @param radiusKm technician's declared coverage radius in kilometres
 */
public record CandidateServiceArea(
        UUID technicianId,
        String label,
        double baseLat,
        double baseLng,
        double radiusKm
) {

    /**
     * Maps a persisted service-area entity to a search candidate record.
     *
     * @param area persisted service-area entity
     * @return candidate record for distance calculation
     */
    public static CandidateServiceArea from(TechnicianServiceArea area) {
        return new CandidateServiceArea(
                area.getTechnicianId(),
                area.getLabel(),
                area.getBaseLat(),
                area.getBaseLng(),
                area.getRadiusKm()
        );
    }
}
