package lk.homefix.search.service;

import lk.homefix.search.routing.RoutingClient;
import lk.homefix.search.routing.RoutingClient.RouteMetrics;
import lk.homefix.search.routing.RoutingClient.RoutingPoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies road-distance caching (24 h TTL), batching, and unroutable pair handling in {@link RouteDistanceService}.
 */
@ExtendWith(MockitoExtension.class)
class RouteDistanceServiceTest {

    private static final RoutingPoint COLOMBO = new RoutingPoint(6.9271, 79.8612);
    private static final RoutingPoint DEHIWALA = new RoutingPoint(6.8511, 79.8659);
    private static final RoutingPoint GALLE = new RoutingPoint(6.0535, 80.2210);

    @Mock
    private RoutingClient routingClient;

    /**
     * Caches route metrics for 24 hours so repeated lookups do not call RoutingClient again,
     * and refreshes after the 24-hour TTL expires.
     */
    @Test
    @DisplayName("caches route distances for 24 hours and refreshes after expiry")
    void cachesFor24HoursAndRefreshesAfterExpiry() {
        AtomicReference<Instant> currentTime = new AtomicReference<>(Instant.parse("2026-12-19T00:00:00Z"));
        Clock mutableClock = new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return currentTime.get();
            }
        };

        RouteDistanceService service = new RouteDistanceService(routingClient, mutableClock);
        RouteMetrics firstMetric = new RouteMetrics(8.4, 900.0);
        RouteMetrics refreshedMetric = new RouteMetrics(8.6, 950.0);

        when(routingClient.routeTo(List.of(DEHIWALA), COLOMBO))
                .thenReturn(List.of(Optional.of(firstMetric)))
                .thenReturn(List.of(Optional.of(refreshedMetric)));

        // First call hits RoutingClient.
        List<Optional<RouteMetrics>> firstResult = service.getDistances(List.of(DEHIWALA), COLOMBO);
        assertThat(firstResult).containsExactly(Optional.of(firstMetric));

        // 23 hours later: still cached, RoutingClient is not called again.
        currentTime.set(currentTime.get().plus(Duration.ofHours(23)));
        List<Optional<RouteMetrics>> cachedResult = service.getDistances(List.of(DEHIWALA), COLOMBO);
        assertThat(cachedResult).containsExactly(Optional.of(firstMetric));
        verify(routingClient, times(1)).routeTo(anyList(), eq(COLOMBO));

        // 25 hours after initial lookup: expired, RoutingClient is called again.
        currentTime.set(currentTime.get().plus(Duration.ofHours(2)));
        List<Optional<RouteMetrics>> refreshedResult = service.getDistances(List.of(DEHIWALA), COLOMBO);
        assertThat(refreshedResult).containsExactly(Optional.of(refreshedMetric));
        verify(routingClient, times(2)).routeTo(anyList(), eq(COLOMBO));
    }

    /**
     * Requests only uncached origins when some origins are already in the cache.
     */
    @Test
    @DisplayName("queries only uncached origins while preserving input order")
    void queriesOnlyUncachedOrigins() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-19T00:00:00Z"), ZoneOffset.UTC);
        RouteDistanceService service = new RouteDistanceService(routingClient, fixedClock);
        RouteMetrics dehiwalaMetric = new RouteMetrics(8.4, 900.0);

        when(routingClient.routeTo(List.of(DEHIWALA), COLOMBO))
                .thenReturn(List.of(Optional.of(dehiwalaMetric)));
        when(routingClient.routeTo(List.of(GALLE), COLOMBO))
                .thenReturn(List.of(Optional.empty()));

        service.getDistances(List.of(DEHIWALA), COLOMBO);
        List<Optional<RouteMetrics>> combined = service.getDistances(List.of(GALLE, DEHIWALA), COLOMBO);

        assertThat(combined).containsExactly(Optional.empty(), Optional.of(dehiwalaMetric));
        verify(routingClient).routeTo(List.of(GALLE), COLOMBO);
    }
}
