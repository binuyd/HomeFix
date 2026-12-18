package lk.homefix.search.service;

import lk.homefix.search.routing.RoutingClient;
import lk.homefix.search.routing.RoutingClient.RouteMetrics;
import lk.homefix.search.routing.RoutingClient.RoutingPoint;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves road distances and travel durations from candidate service-area bases to a property,
 * caching each {@code (origin, destination)} pair in memory for 24 hours.
 */
@Service
public class RouteDistanceService {

    static final Duration CACHE_TTL = Duration.ofHours(24);
    // Keep origins + 1 destination <= 50 so each matrix call stays within OpenRouteService free-tier limits.
    static final int MAX_ORIGINS_PER_BATCH = 49;

    private final RoutingClient routingClient;
    private final Clock clock;
    private final Map<RouteCacheKey, CacheEntry> cache = new ConcurrentHashMap<>();

    /**
     * Creates the route distance service using the system UTC clock.
     *
     * @param routingClient external road-routing adapter
     */
    @Autowired
    public RouteDistanceService(RoutingClient routingClient) {
        this(routingClient, Clock.systemUTC());
    }

    /**
     * Creates the route distance service with an explicit clock for deterministic cache-expiry tests.
     *
     * @param routingClient external road-routing adapter
     * @param clock time source used for 24-hour cache expiration
     */
    public RouteDistanceService(RoutingClient routingClient, Clock clock) {
        this.routingClient = routingClient;
        this.clock = clock;
    }

    /**
     * Returns road metrics for each origin to {@code destination} in the same order as {@code origins}.
     *
     * <p>Unexpired cached pairs are returned without calling {@link RoutingClient}. Uncached or expired
     * pairs are queried in batches and stored for 24 hours.</p>
     *
     * @param origins candidate service-area base coordinates
     * @param destination property coordinates
     * @return one optional {@link RouteMetrics} per origin, in matching order
     */
    public List<Optional<RouteMetrics>> getDistances(List<RoutingPoint> origins, RoutingPoint destination) {
        if (origins.isEmpty()) {
            return List.of();
        }

        Instant now = clock.instant();
        List<Optional<RouteMetrics>> results = new ArrayList<>(origins.size());
        Map<RoutingPoint, List<Integer>> uncachedIndices = new LinkedHashMap<>();

        for (int index = 0; index < origins.size(); index++) {
            RoutingPoint origin = origins.get(index);
            RouteCacheKey key = new RouteCacheKey(origin, destination);
            CacheEntry entry = cache.get(key);
            if (entry != null && entry.expiresAt().isAfter(now)) {
                results.add(entry.metrics());
            } else {
                results.add(Optional.empty());
                uncachedIndices.computeIfAbsent(origin, ignored -> new ArrayList<>()).add(index);
            }
        }

        if (uncachedIndices.isEmpty()) {
            return results;
        }

        List<RoutingPoint> uncachedOrigins = new ArrayList<>(uncachedIndices.keySet());
        Instant expiresAt = now.plus(CACHE_TTL);

        for (int start = 0; start < uncachedOrigins.size(); start += MAX_ORIGINS_PER_BATCH) {
            int end = Math.min(start + MAX_ORIGINS_PER_BATCH, uncachedOrigins.size());
            List<RoutingPoint> batch = uncachedOrigins.subList(start, end);
            List<Optional<RouteMetrics>> batchResults = routingClient.routeTo(batch, destination);

            for (int i = 0; i < batch.size(); i++) {
                RoutingPoint origin = batch.get(i);
                Optional<RouteMetrics> metric = batchResults.get(i);
                cache.put(new RouteCacheKey(origin, destination), new CacheEntry(metric, expiresAt));
                for (int originalIndex : uncachedIndices.get(origin)) {
                    results.set(originalIndex, metric);
                }
            }
        }

        return results;
    }

    private record RouteCacheKey(RoutingPoint origin, RoutingPoint destination) {
    }

    private record CacheEntry(Optional<RouteMetrics> metrics, Instant expiresAt) {
    }
}
