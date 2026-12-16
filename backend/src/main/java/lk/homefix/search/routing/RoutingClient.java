package lk.homefix.search.routing;

import java.util.List;
import java.util.Optional;

/**
 * Provider-neutral port for obtaining road distance and duration from origins to one destination.
 *
 * <p>Implementations return one result for each origin, in the same order. An empty result
 * represents a pair for which the provider could not find a route.</p>
 */
public interface RoutingClient {

    /**
     * Calculates road routes from each origin to the destination.
     *
     * @param origins origin coordinates in request order
     * @param destination destination coordinates
     * @return one optional road distance and duration for each origin, in matching order
     */
    List<Optional<RouteMetrics>> routeTo(List<RoutingPoint> origins, RoutingPoint destination);

    /**
     * Latitude and longitude pair in decimal degrees.
     *
     * @param latitude latitude in decimal degrees
     * @param longitude longitude in decimal degrees
     */
    record RoutingPoint(double latitude, double longitude) {
    }

    /**
     * Road route metrics normalized to kilometres and seconds.
     *
     * @param distanceKm road distance in kilometres
     * @param durationSeconds expected travel duration in seconds, without live traffic
     */
    record RouteMetrics(double distanceKm, double durationSeconds) {
    }
}
