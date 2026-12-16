package lk.homefix.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies CORS origin parsing fails closed and never accepts a wildcard.
 */
class CorsConfigTest {

    /**
     * Preserves each configured origin as a trimmed exact-match allowlist entry.
     */
    @Test
    @DisplayName("comma-separated origins are trimmed and kept as exact origins")
    void parsesExplicitOrigins() {
        CorsConfigurationSource source = new CorsConfig()
                .corsConfigurationSource(" https://web.example , http://localhost:5173 ");
        CorsConfiguration configuration = source.getCorsConfiguration(
                new org.springframework.mock.web.MockHttpServletRequest()
        );

        assertThat(configuration.getAllowedOrigins())
                .containsExactly("https://web.example", "http://localhost:5173");
        assertThat(configuration.getAllowCredentials()).isNull();
    }

    /**
     * Fails startup configuration rather than permitting every website.
     */
    @Test
    @DisplayName("wildcard origin configuration is rejected")
    void rejectsWildcardOrigin() {
        assertThatThrownBy(() -> new CorsConfig().corsConfigurationSource("https://web.example,*"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("wildcard origins");
    }
}
