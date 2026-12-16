package lk.homefix.search.routing;

import com.fasterxml.jackson.databind.ObjectMapper;
import lk.homefix.config.RoutingProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Verifies OpenRouteService matrix request formatting and response normalization with a fake server.
 */
class OpenRouteServiceMatrixClientTest {

    private static final String MATRIX_ENDPOINT =
            "https://routing.example.test/openrouteservice/v2/matrix/driving-car";

    /**
     * Sends ordered [longitude, latitude] sources and converts metre distances to kilometres.
     */
    @Test
    @DisplayName("matrix client uses ORS coordinate order and normalizes the response")
    void sendsMatrixRequestAndNormalizesRoutes() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OpenRouteServiceMatrixClient client = client(builder, "test-api-key");
        server.expect(requestTo(MATRIX_ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "test-api-key"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "locations": [[79.8612, 6.9271], [80.63, 7.29], [79.87, 6.93]],
                          "sources": ["0", "1"],
                          "destinations": ["2"],
                          "metrics": ["distance", "duration"],
                          "units": "m",
                          "resolve_locations": false
                        }
                        """, true))
                .andRespond(withSuccess("""
                        {
                          "distances": [[12345.0], [null]],
                          "durations": [[610.5], [null]]
                        }
                        """, MediaType.APPLICATION_JSON));

        List<Optional<RoutingClient.RouteMetrics>> routes = client.routeTo(
                List.of(
                        new RoutingClient.RoutingPoint(6.9271, 79.8612),
                        new RoutingClient.RoutingPoint(7.29, 80.63)
                ),
                new RoutingClient.RoutingPoint(6.93, 79.87)
        );

        assertThat(routes).hasSize(2);
        assertThat(routes.get(0)).contains(new RoutingClient.RouteMetrics(12.345, 610.5));
        assertThat(routes.get(1)).isEmpty();
        server.verify();
    }

    /**
     * Avoids an unnecessary provider request when there are no origin points.
     */
    @Test
    @DisplayName("matrix client returns immediately for an empty origin list")
    void skipsRequestForNoOrigins() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OpenRouteServiceMatrixClient client = client(builder, "test-api-key");

        assertThat(client.routeTo(List.of(), new RoutingClient.RoutingPoint(6.93, 79.87))).isEmpty();

        server.verify();
    }

    /**
     * Fails before any HTTP request when the provider credential is not configured.
     */
    @Test
    @DisplayName("matrix client does not send a request without an API key")
    void requiresApiKeyBeforeRequest() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OpenRouteServiceMatrixClient client = client(builder, " ");

        assertThatThrownBy(() -> client.routeTo(
                List.of(new RoutingClient.RoutingPoint(6.9271, 79.8612)),
                new RoutingClient.RoutingPoint(6.93, 79.87)
        )).isInstanceOf(IllegalStateException.class)
                .hasMessage("Routing API key is not configured");

        server.verify();
    }

    /** Creates a client using a fake HTTP server and test-only routing configuration. */
    private OpenRouteServiceMatrixClient client(RestClient.Builder builder, String apiKey) {
        return new OpenRouteServiceMatrixClient(
                builder,
                new RoutingProperties(
                        URI.create("https://routing.example.test/openrouteservice"),
                        apiKey,
                        Duration.ofSeconds(2)
                ),
                new ObjectMapper()
        );
    }
}
