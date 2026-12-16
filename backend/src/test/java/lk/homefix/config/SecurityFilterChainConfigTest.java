package lk.homefix.config;

import lk.homefix.auth.service.JwtService;
import lk.homefix.catalog.repo.ServiceCategoryRepository;
import lk.homefix.catalog.web.AdminCategoryController;
import lk.homefix.user.domain.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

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
@Import({
        SecurityFilterChainConfigTest.RoleProtectedTestController.class,
        AdminCategoryController.class
})
@org.springframework.test.context.TestPropertySource(properties =
        "homefix.cors.allowed-origins=http://localhost:5173,http://localhost:3000")
class SecurityFilterChainConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ServiceCategoryRepository serviceCategoryRepository;

    /**
     * Removes the test category created by the administrator integration test.
     */
    @AfterEach
    void cleanCreatedCategory() {
        serviceCategoryRepository.findByName("Security Test Category")
                .ifPresent(serviceCategoryRepository::delete);
    }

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
     * The active service-category catalog is publicly readable for discovery flows.
     */
    @Test
    @DisplayName("category catalog route does not require authentication")
    void categoryCatalogIsPublic() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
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
     * A valid customer JWT is authenticated but denied an admin-only method with JSON 403.
     */
    @Test
    @DisplayName("valid token with wrong role returns 403 JSON")
    void wrongRoleReturnsForbidden() throws Exception {
        String customerToken = jwtService.generateAccessToken(
                UUID.fromString("6c4df391-584d-4c67-b755-90baa73f711a"),
                "customer@example.test",
                Role.CUSTOMER
        );

        mockMvc.perform(get("/test/security/admin")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.path").value("/test/security/admin"));
    }

    /**
     * A valid administrator JWT may create a service category through the real controller.
     */
    @Test
    @DisplayName("admin JWT can create service category")
    void adminCanCreateCategory() throws Exception {
        String adminToken = jwtService.generateAccessToken(
                UUID.fromString("6c4df391-584d-4c67-b755-90baa73f711a"),
                "admin@example.test",
                Role.ADMIN
        );

        mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Security Test Category","active":true}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Security Test Category"));
    }

    /**
     * A valid customer JWT is authenticated but denied by the admin-only category controller.
     */
    @Test
    @DisplayName("customer JWT cannot create service category")
    void customerCannotCreateCategory() throws Exception {
        String customerToken = jwtService.generateAccessToken(
                UUID.fromString("6c4df391-584d-4c67-b755-90baa73f711a"),
                "customer@example.test",
                Role.CUSTOMER
        );

        mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Customer Test Category","active":true}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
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

    /**
     * Test-only endpoint exercises role checks after the real JWT filter authenticates.
     */
    @RestController
    public static class RoleProtectedTestController {

        /**
         * Exposes a method protected to administrator accounts for security tests.
         *
         * @return test marker when called by an administrator
         */
        @GetMapping("/test/security/admin")
        @PreAuthorize("hasRole('ADMIN')")
        public String adminOnly() {
            return "admin";
        }
    }
}
