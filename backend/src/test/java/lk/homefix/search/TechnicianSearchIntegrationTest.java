package lk.homefix.search;

import jakarta.persistence.EntityManager;
import lk.homefix.auth.service.JwtService;
import lk.homefix.catalog.domain.ServiceCategory;
import lk.homefix.property.domain.Property;
import lk.homefix.search.routing.RoutingClient;
import lk.homefix.search.routing.RoutingClient.RouteMetrics;
import lk.homefix.search.routing.RoutingClient.RoutingPoint;
import lk.homefix.technician.domain.TechnicianCategory;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.TechnicianServiceArea;
import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.user.domain.Role;
import lk.homefix.user.domain.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end integration tests for technician search v1 against PostgreSQL with a mocked {@link RoutingClient}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TechnicianSearchIntegrationTest {

    private static final double COLOMBO_LAT = 6.9271;
    private static final double COLOMBO_LNG = 79.8612;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private RoutingClient routingClient;

    /**
     * Verifies that search excludes unapproved technicians, wrong-category technicians,
     * and road distances exceeding the service-area radius, while allowing a technician
     * whose second service area is eligible.
     */
    @Test
    @DisplayName("search excludes non-approved, wrong-category, and out-of-radius areas while matching second area")
    void filtersAndRanksEligibleTechniciansEndToEnd() throws Exception {
        User customerA = persistUser("search.customer.a@example.test", "Customer A", Role.CUSTOMER);
        User customerB = persistUser("search.customer.b@example.test", "Customer B", Role.CUSTOMER);
        Property property = persistProperty(customerA.getId(), "Colombo Home", COLOMBO_LAT, COLOMBO_LNG);

        ServiceCategory plumbing = persistCategory("Search Integration Plumbing");
        ServiceCategory electrical = persistCategory("Search Integration Electrical");

        // 1. Approved technician with two areas: first far away (Galle), second eligible (Dehiwala).
        TechnicianProfile secondAreaTech = persistTechnician(
                "search.tech.second@example.test",
                "Second Area Plumber",
                VerificationStatus.APPROVED
        );
        entityManager.persist(new TechnicianCategory(secondAreaTech.getId(), plumbing.getId()));
        entityManager.persist(new TechnicianServiceArea(secondAreaTech.getId(), "Galle", 6.0535, 80.2210, 10.0));
        entityManager.persist(new TechnicianServiceArea(secondAreaTech.getId(), "Dehiwala", 6.8511, 79.8659, 15.0));

        // 2. Approved technician whose road distance (7.8 km) exceeds declared radius (5.0 km).
        TechnicianProfile outOfRoadRadiusTech = persistTechnician(
                "search.tech.outradius@example.test",
                "Too Far Plumber",
                VerificationStatus.APPROVED
        );
        entityManager.persist(new TechnicianCategory(outOfRoadRadiusTech.getId(), plumbing.getId()));
        entityManager.persist(new TechnicianServiceArea(outOfRoadRadiusTech.getId(), "Nugegoda", 6.8649, 79.8997, 5.0));

        // 3. Pending technician inside bounding box and offering plumbing -> excluded.
        TechnicianProfile pendingTech = persistTechnician(
                "search.tech.pending@example.test",
                "Pending Plumber",
                VerificationStatus.PENDING
        );
        entityManager.persist(new TechnicianCategory(pendingTech.getId(), plumbing.getId()));
        entityManager.persist(new TechnicianServiceArea(pendingTech.getId(), "Bambalapitiya", 6.8935, 79.8555, 15.0));

        // 4. Approved technician inside bounding box offering only electrical -> excluded.
        TechnicianProfile wrongCategoryTech = persistTechnician(
                "search.tech.electrical@example.test",
                "Approved Electrician",
                VerificationStatus.APPROVED
        );
        entityManager.persist(new TechnicianCategory(wrongCategoryTech.getId(), electrical.getId()));
        entityManager.persist(new TechnicianServiceArea(wrongCategoryTech.getId(), "Kollupitiya", 6.9147, 79.8501, 15.0));

        entityManager.flush();

        when(routingClient.routeTo(anyList(), any(RoutingPoint.class)))
                .thenAnswer(invocation -> {
                    List<RoutingPoint> origins = invocation.getArgument(0);
                    return origins.stream()
                            .map(origin -> {
                                // Dehiwala -> 9.44 km road distance (eligible, rounds to 9.4)
                                if (Math.abs(origin.latitude() - 6.8511) < 0.0001) {
                                    return Optional.of(new RouteMetrics(9.44, 1200.0));
                                }
                                // Nugegoda -> 7.80 km road distance (exceeds 5.0 km area radius)
                                if (Math.abs(origin.latitude() - 6.8649) < 0.0001) {
                                    return Optional.of(new RouteMetrics(7.80, 900.0));
                                }
                                return Optional.<RouteMetrics>empty();
                            })
                            .toList();
                });

        String customerAToken = jwtService.generateAccessToken(customerA.getId(), customerA.getEmail(), Role.CUSTOMER);
        String customerBToken = jwtService.generateAccessToken(customerB.getId(), customerB.getEmail(), Role.CUSTOMER);

        mockMvc.perform(get("/api/v1/technicians/search")
                        .header("Authorization", "Bearer " + customerAToken)
                        .param("propertyId", property.getId().toString())
                        .param("categoryId", plumbing.getId().toString())
                        .param("radiusKm", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].technicianId").value(secondAreaTech.getId().toString()))
                .andExpect(jsonPath("$[0].displayName").value("Second Area Plumber"))
                .andExpect(jsonPath("$[0].serviceAreaLabel").value("Dehiwala"))
                .andExpect(jsonPath("$[0].distanceKm").value(9.4))
                .andExpect(jsonPath("$[0].distanceAvailable").value(true));

        // Ownership isolation: Customer B cannot search using Customer A's property.
        mockMvc.perform(get("/api/v1/technicians/search")
                        .header("Authorization", "Bearer " + customerBToken)
                        .param("propertyId", property.getId().toString())
                        .param("categoryId", plumbing.getId().toString()))
                .andExpect(status().isNotFound());
    }

    /**
     * Verifies that when the routing provider times out or fails, the endpoint returns
     * bounding-box candidates with distanceAvailable=false and null distanceKm.
     */
    @Test
    @DisplayName("search falls back to bounding-box candidates when routing fails")
    void fallsBackWhenRoutingFails() throws Exception {
        User customer = persistUser("search.fallback.customer@example.test", "Fallback Customer", Role.CUSTOMER);
        Property property = persistProperty(customer.getId(), "Colombo Flat", COLOMBO_LAT, COLOMBO_LNG);
        ServiceCategory plumbing = persistCategory("Search Fallback Plumbing");

        TechnicianProfile tech = persistTechnician(
                "search.fallback.tech@example.test",
                "Fallback Plumber",
                VerificationStatus.APPROVED
        );
        entityManager.persist(new TechnicianCategory(tech.getId(), plumbing.getId()));
        entityManager.persist(new TechnicianServiceArea(tech.getId(), "Nugegoda", 6.8649, 79.8997, 15.0));
        entityManager.flush();

        when(routingClient.routeTo(anyList(), any(RoutingPoint.class)))
                .thenThrow(new ResourceAccessException("Read timed out"));

        String token = jwtService.generateAccessToken(customer.getId(), customer.getEmail(), Role.CUSTOMER);

        mockMvc.perform(get("/api/v1/technicians/search")
                        .header("Authorization", "Bearer " + token)
                        .param("propertyId", property.getId().toString())
                        .param("categoryId", plumbing.getId().toString())
                        .param("radiusKm", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].technicianId").value(tech.getId().toString()))
                .andExpect(jsonPath("$[0].serviceAreaLabel").value("Nugegoda"))
                .andExpect(jsonPath("$[0].distanceKm").doesNotExist())
                .andExpect(jsonPath("$[0].distanceAvailable").value(false));
    }

    private User persistUser(String email, String fullName, Role role) {
        User user = new User(email, "$2a$10$test-hash-value-not-used", fullName, "+94770000000", role);
        entityManager.persist(user);
        return user;
    }

    private Property persistProperty(UUID ownerId, String name, double lat, double lng) {
        Property property = new Property(
                ownerId,
                name,
                "100 Galle Rd",
                "Colombo",
                "Colombo",
                lat,
                lng,
                "House",
                null
        );
        entityManager.persist(property);
        return property;
    }

    private ServiceCategory persistCategory(String name) {
        ServiceCategory category = new ServiceCategory(name);
        entityManager.persist(category);
        return category;
    }

    private TechnicianProfile persistTechnician(String email, String displayName, VerificationStatus status) {
        User user = persistUser(email, displayName, Role.TECHNICIAN);
        TechnicianProfile profile = new TechnicianProfile(user.getId(), displayName, "Experienced", 4);
        profile.setVerificationStatus(status);
        entityManager.persist(profile);
        return profile;
    }
}
