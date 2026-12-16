package lk.homefix.search.routing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lk.homefix.config.RoutingProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Calls the OpenRouteService driving-car matrix endpoint and normalizes its results.
 *
 * <p>Only coordinate pairs are sent to the provider. The API key is attached server-side
 * and is never included in an exception message.</p>
 */
public class OpenRouteServiceMatrixClient implements RoutingClient {

    private static final String MATRIX_PATH = "/v2/matrix/driving-car";

    private final RestClient restClient;
    private final URI matrixEndpoint;
    private final String apiKey;
    private final ObjectMapper objectMapper;

    /**
     * Creates the provider client using an HTTP builder, routing configuration and JSON mapper.
     *
     * @param restClientBuilder HTTP client builder with the configured timeouts
     * @param properties provider base URL and server-side API key
     * @param objectMapper mapper for the provider's matrix request and response
     */
    public OpenRouteServiceMatrixClient(
            RestClient.Builder restClientBuilder,
            RoutingProperties properties,
            ObjectMapper objectMapper
    ) {
        this.restClient = restClientBuilder.build();
        String baseUrl = properties.apiUrl().toString().replaceAll("/+$", "");
        this.matrixEndpoint = URI.create(baseUrl + MATRIX_PATH);
        this.apiKey = properties.apiKey();
        this.objectMapper = objectMapper;
    }

    /**
     * Requests distance and duration from every origin to one destination.
     *
     * @param origins origin coordinates in request order
     * @param destination destination coordinates
     * @return one optional route result per origin, in matching order
     * @throws IllegalStateException when the API key is missing or the response is malformed
     */
    @Override
    public List<Optional<RouteMetrics>> routeTo(List<RoutingPoint> origins, RoutingPoint destination) {
        if (origins.isEmpty()) {
            return List.of();
        }
        if (apiKey.isBlank()) {
            throw new IllegalStateException("Routing API key is not configured");
        }

        JsonNode response = restClient.post()
                .uri(matrixEndpoint)
                .header(HttpHeaders.AUTHORIZATION, apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(createRequest(origins, destination))
                .retrieve()
                .body(JsonNode.class);
        return parseResponse(response, origins.size());
    }

    /** Creates the ORS matrix payload using its required longitude/latitude coordinate order. */
    private ObjectNode createRequest(List<RoutingPoint> origins, RoutingPoint destination) {
        ObjectNode request = objectMapper.createObjectNode();
        ArrayNode locations = request.putArray("locations");
        ArrayNode sources = request.putArray("sources");

        for (int index = 0; index < origins.size(); index++) {
            locations.add(coordinates(origins.get(index)));
            sources.add(Integer.toString(index));
        }
        locations.add(coordinates(destination));
        request.putArray("destinations").add(Integer.toString(origins.size()));
        request.putArray("metrics").add("distance").add("duration");
        request.put("units", "m");
        // Street-name resolution is unnecessary for ranking and would return extra location data.
        request.put("resolve_locations", false);
        return request;
    }

    /** Converts a stored latitude/longitude point to the provider's [longitude, latitude] tuple. */
    private ArrayNode coordinates(RoutingPoint point) {
        ArrayNode coordinates = objectMapper.createArrayNode();
        coordinates.add(point.longitude());
        coordinates.add(point.latitude());
        return coordinates;
    }

    /** Parses one route result per requested origin and converts provider metres into kilometres. */
    private List<Optional<RouteMetrics>> parseResponse(JsonNode response, int originCount) {
        if (response == null) {
            throw new IllegalStateException("Routing provider returned an empty response");
        }
        JsonNode distances = response.path("distances");
        JsonNode durations = response.path("durations");
        if (!distances.isArray() || !durations.isArray()
                || distances.size() != originCount || durations.size() != originCount) {
            throw new IllegalStateException("Routing provider returned an invalid matrix shape");
        }

        List<Optional<RouteMetrics>> routes = new ArrayList<>(originCount);
        for (int index = 0; index < originCount; index++) {
            JsonNode distanceRow = distances.get(index);
            JsonNode durationRow = durations.get(index);
            if (!distanceRow.isArray() || distanceRow.isEmpty()
                    || !durationRow.isArray() || durationRow.isEmpty()) {
                throw new IllegalStateException("Routing provider returned an invalid matrix row");
            }

            JsonNode distanceMeters = distanceRow.get(0);
            JsonNode durationSeconds = durationRow.get(0);
            if (distanceMeters == null || distanceMeters.isNull()
                    || durationSeconds == null || durationSeconds.isNull()) {
                routes.add(Optional.empty());
                continue;
            }
            if (!distanceMeters.isNumber() || !durationSeconds.isNumber()
                    || !Double.isFinite(distanceMeters.doubleValue())
                    || !Double.isFinite(durationSeconds.doubleValue())
                    || distanceMeters.doubleValue() < 0 || durationSeconds.doubleValue() < 0) {
                throw new IllegalStateException("Routing provider returned invalid route metrics");
            }
            routes.add(Optional.of(new RouteMetrics(
                    distanceMeters.doubleValue() / 1000.0,
                    durationSeconds.doubleValue()
            )));
        }
        return List.copyOf(routes);
    }
}
