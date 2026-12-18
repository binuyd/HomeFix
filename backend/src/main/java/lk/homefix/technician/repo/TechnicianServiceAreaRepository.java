package lk.homefix.technician.repo;

import lk.homefix.technician.domain.TechnicianServiceArea;
import lk.homefix.technician.domain.VerificationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for technician-declared service areas.
 */
public interface TechnicianServiceAreaRepository
        extends JpaRepository<TechnicianServiceArea, UUID> {

    /**
     * Mean Earth radius in kilometres used to convert a search radius into degree deltas.
     */
    double EARTH_RADIUS_KM = 6371.0;

    /**
     * Lists a profile's service areas in stable label order.
     *
     * @param technicianId technician profile UUID
     * @return service areas sorted by label
     */
    List<TechnicianServiceArea> findAllByTechnicianIdOrderByLabelAsc(UUID technicianId);

    /**
     * Finds an area only when it belongs to the requested technician profile.
     *
     * @param id service-area UUID
     * @param technicianId technician profile UUID
     * @return matching owned area, if present
     */
    Optional<TechnicianServiceArea> findByIdAndTechnicianId(UUID id, UUID technicianId);

    /**
     * Pre-filters candidate service areas within a lat/lng bounding box for technicians
     * in the requested verification state who offer the requested service category.
     *
     * <p>How the bounding box is computed:
     * <ul>
     *   <li>{@code deltaLat = toDegrees(radiusKm / 6371.0)}</li>
     *   <li>{@code deltaLng = toDegrees(radiusKm / (6371.0 * cos(toRadians(centerLat))))}
     *       (clamped to {@code [-180, 180]} and widened to full longitude near the poles)</li>
     * </ul>
     * Because road distance is never shorter than straight-line distance and this box encloses
     * the circle of radius {@code radiusKm}, no eligible service area can be excluded before
     * calling the routing API.</p>
     *
     * @param verificationStatus required technician verification status (typically {@code APPROVED})
     * @param categoryId requested service category UUID
     * @param minLat minimum latitude of the bounding box in degrees
     * @param maxLat maximum latitude of the bounding box in degrees
     * @param minLng minimum longitude of the bounding box in degrees
     * @param maxLng maximum longitude of the bounding box in degrees
     * @param pageable page/limit cap before calling the external routing API
     * @return candidate service areas inside the bounding box
     */
    @Query("""
            SELECT area
            FROM TechnicianServiceArea area
            JOIN TechnicianProfile profile ON profile.id = area.technicianId
            JOIN TechnicianCategory category ON category.technicianId = profile.id
            WHERE profile.verificationStatus = :verificationStatus
              AND category.categoryId = :categoryId
              AND area.baseLat BETWEEN :minLat AND :maxLat
              AND area.baseLng BETWEEN :minLng AND :maxLng
            ORDER BY area.technicianId ASC, area.label ASC
            """)
    List<TechnicianServiceArea> findCandidatesInBoundingBox(
            @Param("verificationStatus") VerificationStatus verificationStatus,
            @Param("categoryId") UUID categoryId,
            @Param("minLat") double minLat,
            @Param("maxLat") double maxLat,
            @Param("minLng") double minLng,
            @Param("maxLng") double maxLng,
            Pageable pageable
    );

    /**
     * Convenience overload that computes the bounding box from a property center and radius.
     *
     * @param verificationStatus required technician verification status
     * @param categoryId requested service category UUID
     * @param centerLat property latitude in degrees
     * @param centerLng property longitude in degrees
     * @param radiusKm search radius in kilometres
     * @param pageable page/limit cap before calling the external routing API
     * @return candidate service areas inside the computed bounding box
     */
    default List<TechnicianServiceArea> findCandidatesInBoundingBox(
            VerificationStatus verificationStatus,
            UUID categoryId,
            double centerLat,
            double centerLng,
            double radiusKm,
            Pageable pageable
    ) {
        BoundingBox box = BoundingBox.around(centerLat, centerLng, radiusKm);
        return findCandidatesInBoundingBox(
                verificationStatus,
                categoryId,
                box.minLat(),
                box.maxLat(),
                box.minLng(),
                box.maxLng(),
                pageable
        );
    }

    /**
     * Axis-aligned latitude/longitude bounding box used for SQL pre-filtering.
     *
     * @param minLat minimum latitude in degrees
     * @param maxLat maximum latitude in degrees
     * @param minLng minimum longitude in degrees
     * @param maxLng maximum longitude in degrees
     */
    record BoundingBox(double minLat, double maxLat, double minLng, double maxLng) {

        /**
         * Computes a conservative bounding box around {@code (centerLat, centerLng)} for
         * {@code radiusKm}.
         *
         * @param centerLat center latitude in degrees
         * @param centerLng center longitude in degrees
         * @param radiusKm positive radius in kilometres
         * @return bounding box enclosing the search circle
         */
        public static BoundingBox around(double centerLat, double centerLng, double radiusKm) {
            if (radiusKm <= 0) {
                throw new IllegalArgumentException("radiusKm must be positive");
            }
            // 1 radian on a sphere of radius R corresponds to R km along any meridian.
            double deltaLat = Math.toDegrees(radiusKm / EARTH_RADIUS_KM);
            double minLat = Math.max(-90.0, centerLat - deltaLat);
            double maxLat = Math.min(90.0, centerLat + deltaLat);

            // Longitude degrees shrink by cos(latitude) away from the equator.
            double cosLat = Math.cos(Math.toRadians(centerLat));
            double deltaLng = cosLat < 1e-6
                    ? 180.0
                    : Math.toDegrees(radiusKm / (EARTH_RADIUS_KM * cosLat));
            double minLng = Math.max(-180.0, centerLng - deltaLng);
            double maxLng = Math.min(180.0, centerLng + deltaLng);

            return new BoundingBox(minLat, maxLat, minLng, maxLng);
        }
    }
}
