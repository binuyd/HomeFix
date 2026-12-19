package lk.homefix.search.service;

import lk.homefix.common.exception.ValidationException;
import lk.homefix.property.dto.PropertyResponse;
import lk.homefix.property.service.PropertyService;
import lk.homefix.search.dto.TechnicianSearchResult;
import lk.homefix.search.routing.RoutingClient.RouteMetrics;
import lk.homefix.search.routing.RoutingClient.RoutingPoint;
import lk.homefix.technician.dto.CandidateServiceArea;
import lk.homefix.technician.dto.PublicTechnicianResponse;
import lk.homefix.technician.service.TechnicianSearchLookupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Property-anchored technician discovery service (Search v1: road distance and eligibility).
 *
 * <p>Uses the selected property's stored coordinates rather than any live device location,
 * pre-filters service areas in SQL, resolves road distances through {@link RouteDistanceService},
 * keeps each technician's smallest eligible service-area distance, and sorts by distance ascending.</p>
 */
@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);
    static final double DEFAULT_SEARCH_RADIUS_KM = 50.0;
    static final int MAX_CANDIDATE_AREAS = 30;

    private final PropertyService propertyService;
    private final TechnicianSearchLookupService technicianSearchLookupService;
    private final RouteDistanceService routeDistanceService;

    /**
     * Creates SearchService v1 with property, technician lookup, and route-distance ports.
     *
     * @param propertyService loads and verifies ownership of the target property
     * @param technicianSearchLookupService pre-filters candidate service areas and loads approved profiles
     * @param routeDistanceService resolves cached road distances from service areas to the property
     */
    public SearchService(
            PropertyService propertyService,
            TechnicianSearchLookupService technicianSearchLookupService,
            RouteDistanceService routeDistanceService
    ) {
        this.propertyService = propertyService;
        this.technicianSearchLookupService = technicianSearchLookupService;
        this.routeDistanceService = routeDistanceService;
    }

    /**
     * Finds eligible approved technicians for a customer's property and service category,
     * sorted by road distance ascending.
     *
     * @param customerId authenticated customer account UUID
     * @param propertyId target property UUID (must belong to {@code customerId})
     * @param categoryId requested service category UUID
     * @param radiusKm optional maximum road distance in kilometres; uses default bounding radius when null
     * @return eligible technicians sorted by smallest eligible road distance
     * @throws ValidationException if {@code radiusKm} is provided and not positive
     */
    @Transactional(readOnly = true)
    public List<TechnicianSearchResult> search(
            UUID customerId,
            UUID propertyId,
            UUID categoryId,
            Double radiusKm
    ) {
        if (radiusKm != null && radiusKm <= 0) {
            throw new ValidationException("radiusKm must be positive");
        }

        // Ownership check: only the property owner may search technicians for this property.
        PropertyResponse property = propertyService.getOwnProperty(customerId, propertyId);

        double boundingRadiusKm = radiusKm != null ? radiusKm : DEFAULT_SEARCH_RADIUS_KM;
        List<CandidateServiceArea> candidates = technicianSearchLookupService.findCandidateServiceAreas(
                categoryId,
                property.latitude(),
                property.longitude(),
                boundingRadiusKm,
                MAX_CANDIDATE_AREAS
        );
        if (candidates.isEmpty()) {
            return List.of();
        }

        List<RoutingPoint> origins = candidates.stream()
                .map(area -> new RoutingPoint(area.baseLat(), area.baseLng()))
                .toList();
        RoutingPoint destination = new RoutingPoint(property.latitude(), property.longitude());
        List<Optional<RouteMetrics>> routeResults;
        try {
            routeResults = routeDistanceService.getDistances(origins, destination);
        } catch (RuntimeException exception) {
            // Routing provider failure must not block discovery: fall back to bounding-box candidates.
            log.warn("Routing service unavailable ({}); returning bounding-box candidates without distances",
                    exception.getClass().getSimpleName());
            return fallbackResults(candidates);
        }

        // Keep only the smallest eligible service-area distance for each technician.
        Map<UUID, EligibleAreaMatch> bestByTechnician = new HashMap<>();
        for (int index = 0; index < candidates.size(); index++) {
            Optional<RouteMetrics> maybeRoute = routeResults.get(index);
            if (maybeRoute.isEmpty()) {
                // Unroutable pairs are not eligible through that service area.
                continue;
            }
            CandidateServiceArea area = candidates.get(index);
            double distanceKm = maybeRoute.get().distanceKm();
            boolean withinAreaRadius = distanceKm <= area.radiusKm();
            boolean withinCustomerRadius = radiusKm == null || distanceKm <= radiusKm;
            if (!withinAreaRadius || !withinCustomerRadius) {
                continue;
            }

            EligibleAreaMatch existing = bestByTechnician.get(area.technicianId());
            if (existing == null || distanceKm < existing.distanceKm()) {
                bestByTechnician.put(
                        area.technicianId(),
                        new EligibleAreaMatch(area.label(), distanceKm)
                );
            }
        }

        if (bestByTechnician.isEmpty()) {
            return List.of();
        }

        Map<UUID, PublicTechnicianResponse> profiles =
                technicianSearchLookupService.getApprovedProfilesByIds(bestByTechnician.keySet());

        return bestByTechnician.entrySet().stream()
                .filter(entry -> profiles.containsKey(entry.getKey()))
                .map(entry -> {
                    PublicTechnicianResponse profile = profiles.get(entry.getKey());
                    EligibleAreaMatch match = entry.getValue();
                    return new TechnicianSearchResult(
                            profile.id(),
                            profile.displayName(),
                            profile.bio(),
                            profile.experienceYears(),
                            match.areaLabel(),
                            // Expose approximate road distance rounded to 0.1 km, never exact coordinates.
                            roundToOneDecimal(match.distanceKm()),
                            true
                    );
                })
                .sorted(Comparator.comparing(TechnicianSearchResult::distanceKm)
                        .thenComparing(TechnicianSearchResult::technicianId))
                .toList();
    }

    private List<TechnicianSearchResult> fallbackResults(List<CandidateServiceArea> candidates) {
        Map<UUID, String> areaLabelByTechnician = new LinkedHashMap<>();
        for (CandidateServiceArea area : candidates) {
            areaLabelByTechnician.putIfAbsent(area.technicianId(), area.label());
        }
        Map<UUID, PublicTechnicianResponse> profiles =
                technicianSearchLookupService.getApprovedProfilesByIds(areaLabelByTechnician.keySet());

        return areaLabelByTechnician.entrySet().stream()
                .filter(entry -> profiles.containsKey(entry.getKey()))
                .map(entry -> {
                    PublicTechnicianResponse profile = profiles.get(entry.getKey());
                    return new TechnicianSearchResult(
                            profile.id(),
                            profile.displayName(),
                            profile.bio(),
                            profile.experienceYears(),
                            entry.getValue(),
                            null,
                            false
                    );
                })
                .sorted(Comparator.comparing(TechnicianSearchResult::displayName)
                        .thenComparing(TechnicianSearchResult::technicianId))
                .toList();
    }

    private static double roundToOneDecimal(double distanceKm) {
        return Math.round(distanceKm * 10.0) / 10.0;
    }

    private record EligibleAreaMatch(String areaLabel, double distanceKm) {
    }
}
