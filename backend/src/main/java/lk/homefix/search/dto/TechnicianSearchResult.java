package lk.homefix.search.dto;

import java.util.UUID;

/**
 * Customer-facing technician search result for Search v1.
 *
 * <p>Exposes only the technician's public profile fields, approximate road distance,
 * and declared service-area label — never exact base coordinates.</p>
 *
 * @param technicianId approved technician profile UUID
 * @param displayName customer-facing display name
 * @param bio optional technician biography
 * @param experienceYears years of experience
 * @param serviceAreaLabel label of the closest eligible service area
 * @param distanceKm road distance in kilometres (or {@code null} when routing is unavailable)
 * @param distanceAvailable {@code true} when road distance was obtained from routing
 */
public record TechnicianSearchResult(
        UUID technicianId,
        String displayName,
        String bio,
        int experienceYears,
        String serviceAreaLabel,
        Double distanceKm,
        boolean distanceAvailable
) {
}
