package lk.homefix.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lk.homefix.search.routing.OpenRouteServiceMatrixClient;
import lk.homefix.search.routing.RoutingClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

/**
 * Registers typed configuration for the routing provider.
 */
@Configuration
@EnableConfigurationProperties(RoutingProperties.class)
public class RoutingConfig {

    /**
     * Creates the server-side matrix client with bounded connection and response waits.
     *
     * @param properties validated routing provider configuration
     * @param objectMapper application JSON mapper for matrix requests and responses
     * @return provider client used by technician search
     */
    @Bean
    public RoutingClient routingClient(RoutingProperties properties, ObjectMapper objectMapper) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.timeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        // The request timeout bounds waiting for the provider response as well as connection setup.
        requestFactory.setReadTimeout(properties.timeout());
        return new OpenRouteServiceMatrixClient(
                RestClient.builder().requestFactory(requestFactory),
                properties,
                objectMapper
        );
    }
}
