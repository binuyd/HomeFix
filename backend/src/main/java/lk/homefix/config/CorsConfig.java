package lk.homefix.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Configures browser access to the API for explicitly allowed web origins.
 *
 * <p>Origins are supplied as a comma-separated environment-backed setting;
 * wildcard origins are rejected to prevent accidentally exposing credentialed
 * or authenticated API responses to every website.</p>
 */
@Configuration
public class CorsConfig {

    /**
     * Builds the CORS policy for REST endpoints.
     *
     * @param allowedOrigins comma-separated exact origins from configuration
     * @return CORS source used by Spring Security before authentication
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${homefix.cors.allowed-origins:http://localhost:5173}") String allowedOrigins
    ) {
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
        if (origins.contains("*")) {
            throw new IllegalArgumentException("CORS origins must be explicit; wildcard origins are not allowed");
        }

        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}
