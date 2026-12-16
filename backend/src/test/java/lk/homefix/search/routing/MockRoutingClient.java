package lk.homefix.search.routing;

import java.util.List;
import java.util.Optional;

/**
 * Deterministic test implementation of the routing port; it never calls an external service.
 */
public class MockRoutingClient implements RoutingClient {

    private final List<Optional<RouteMetrics>> routes;

    /**
     * Creates a mock that returns the supplied route result for each requested origin.
     *
     * @param routes route outcomes in the same order expected from {@link #routeTo(List, RoutingPoint)}
     */
    public MockRoutingClient(List<Optional<RouteMetrics>> routes) {
        this.routes = List.copyOf(routes);
    }

    /**
     * Returns the configured route outcomes without making a network request.
     *
     * @param origins origin coordinates in request order
     * @param destination destination coordinates
     * @return configured route results
     * @throws IllegalArgumentException if configured outcomes do not match the origin count
     */
    @Override
    public List<Optional<RouteMetrics>> routeTo(List<RoutingPoint> origins, RoutingPoint destination) {
        if (origins.size() != routes.size()) {
            throw new IllegalArgumentException("Configured route count must match origin count");
        }
        return routes;
    }
}
