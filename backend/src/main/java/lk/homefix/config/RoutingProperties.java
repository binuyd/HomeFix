package lk.homefix.config;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

/**
 * Server-side connection settings for the road-routing provider.
 *
 * @param apiUrl provider base URL; the matrix client appends its endpoint path
 * @param apiKey secret provider credential, kept out of client responses and logs
 * @param timeout maximum duration for a routing request
 */
@Validated
@ConfigurationProperties(prefix = "homefix.routing")
public record RoutingProperties(
        @NotNull URI apiUrl,
        @NotNull String apiKey,
        @NotNull Duration timeout
) {

    /**
     * Describes routing settings without rendering the provider credential.
     *
     * @return configuration summary with the API key redacted
     */
    @Override
    public String toString() {
        return "RoutingProperties[apiUrl=" + apiUrl + ", apiKey=[REDACTED], timeout=" + timeout + "]";
    }
}
