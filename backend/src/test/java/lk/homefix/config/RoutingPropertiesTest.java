package lk.homefix.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lk.homefix.search.routing.RoutingClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.net.URI;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies routing provider settings bind from Spring configuration without network access.
 */
class RoutingPropertiesTest {

    /**
     * Binds the provider URL, backend-only key, and finite request timeout.
     */
    @Test
    @DisplayName("routing properties bind the configured server-side provider settings")
    void bindsRoutingProperties() {
        new ApplicationContextRunner()
                .withUserConfiguration(RoutingConfig.class)
                .withBean(ObjectMapper.class, ObjectMapper::new)
                .withPropertyValues(
                        "homefix.routing.api-url=https://routing.example.test/openrouteservice",
                        "homefix.routing.api-key=test-routing-key",
                        "homefix.routing.timeout=3s"
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(RoutingProperties.class);
                    assertThat(context).hasSingleBean(RoutingClient.class);
                    RoutingProperties properties = context.getBean(RoutingProperties.class);
                    assertThat(properties.apiUrl())
                            .isEqualTo(URI.create("https://routing.example.test/openrouteservice"));
                    assertThat(properties.apiKey()).isEqualTo("test-routing-key");
                    assertThat(properties.timeout()).isEqualTo(Duration.ofSeconds(3));
                    assertThat(properties.toString()).doesNotContain("test-routing-key");
                    assertThat(properties.toString()).contains("[REDACTED]");
                });
    }
}
