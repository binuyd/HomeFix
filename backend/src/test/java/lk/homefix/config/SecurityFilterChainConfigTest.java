package lk.homefix.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the public/protected route policy and stateless security behavior.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@org.springframework.test.context.TestPropertySource(properties =
        "homefix.cors.allowed-origins=http://localhost:5173,http://localhost:3000")
class SecurityFilterChainConfigTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * Auth endpoints remain anonymous and return normal validation responses.
     */
    @Test
    @DisplayName("public auth endpoint does not require a bearer token")
    void authEndpointIsPublic() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.status").value(400));
    }

    /**
     * Public verification routes reach MVC without JWT authentication.
     */
    @Test
    @DisplayName("public routes are not rejected by the JWT policy")
    void publicRouteIsAnonymous() throws Exception {
        mockMvc.perform(get("/public/receipts/HF-NOT-A-REAL-CODE/verify"))
                .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotEqualTo(401));
    }

    /**
     * An application route without credentials is rejected by the JSON 401 entry point.
     */
    @Test
    @DisplayName("protected route without bearer token returns 401 JSON")
    void protectedRouteRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/properties"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.path").value("/api/v1/properties"));
    }

    /**
     * A malformed bearer credential does not create an authenticated session.
     */
    @Test
    @DisplayName("malformed bearer credential remains unauthenticated")
    void malformedBearerReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/properties")
                        .header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    /**
     * Accepts preflight requests from a configured exact origin without requiring JWT.
     */
    @Test
    @DisplayName("configured origin receives CORS headers on preflight")
    void allowsConfiguredOriginPreflight() throws Exception {
        mockMvc.perform(options("/api/v1/properties")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    /**
     * Rejects preflight requests from origins that are not in the configured allowlist.
     */
    @Test
    @DisplayName("unconfigured origin does not receive CORS permission")
    void rejectsUnconfiguredOriginPreflight() throws Exception {
        mockMvc.perform(options("/api/v1/properties")
                        .header("Origin", "https://attacker.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
