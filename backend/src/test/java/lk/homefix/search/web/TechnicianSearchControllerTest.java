package lk.homefix.search.web;

import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.common.exception.NotFoundException;
import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.search.dto.TechnicianSearchResult;
import lk.homefix.search.service.SearchService;
import lk.homefix.user.domain.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises {@link TechnicianSearchController} query binding, principal passing, and ownership error mapping.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianSearchControllerTest {

    @Mock
    private SearchService searchService;

    private MockMvc mockMvc;
    private AuthenticatedUser principal;

    /**
     * Builds standalone MVC with the authenticated principal resolver and shared error advice.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TechnicianSearchController(searchService))
                .setControllerAdvice(new RestExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        principal = new AuthenticatedUser(
                UUID.fromString("2f369ede-2e3d-41aa-bda6-f86a28cfe40d"),
                "customer@example.test",
                Role.CUSTOMER
        );
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        principal,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
                )
        );
    }

    /**
     * Clears thread-local security context after each test.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Delegates search query parameters with the caller's principal ID and returns JSON results.
     */
    @Test
    @DisplayName("GET /technicians/search returns eligible results for the authenticated customer")
    void searchesTechniciansForOwnedProperty() throws Exception {
        UUID propertyId = UUID.fromString("af8ec8fc-d895-47be-95df-38a224d558bb");
        UUID categoryId = UUID.fromString("11111111-2222-3333-4444-555555555555");
        UUID technicianId = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");

        when(searchService.search(principal.id(), propertyId, categoryId, 15.0))
                .thenReturn(List.of(new TechnicianSearchResult(
                        technicianId,
                        "Nimal Perera",
                        "Licensed AC technician",
                        6,
                        "Nugegoda",
                        4.2,
                        true
                )));

        mockMvc.perform(get("/api/v1/technicians/search")
                        .param("propertyId", propertyId.toString())
                        .param("categoryId", categoryId.toString())
                        .param("radiusKm", "15.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].technicianId").value(technicianId.toString()))
                .andExpect(jsonPath("$[0].displayName").value("Nimal Perera"))
                .andExpect(jsonPath("$[0].serviceAreaLabel").value("Nugegoda"))
                .andExpect(jsonPath("$[0].distanceKm").value(4.2))
                .andExpect(jsonPath("$[0].distanceAvailable").value(true));

        verify(searchService).search(principal.id(), propertyId, categoryId, 15.0);
    }

    /**
     * Omits optional radiusKm and passes null to the service.
     */
    @Test
    @DisplayName("GET /technicians/search allows omitting radiusKm")
    void allowsOmittingRadiusKm() throws Exception {
        UUID propertyId = UUID.fromString("af8ec8fc-d895-47be-95df-38a224d558bb");
        UUID categoryId = UUID.fromString("11111111-2222-3333-4444-555555555555");

        when(searchService.search(principal.id(), propertyId, categoryId, null))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/technicians/search")
                        .param("propertyId", propertyId.toString())
                        .param("categoryId", categoryId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        verify(searchService).search(principal.id(), propertyId, categoryId, null);
    }

    /**
     * Returns 404 when the requested property is missing or owned by another customer.
     */
    @Test
    @DisplayName("GET /technicians/search returns 404 when property ownership check fails")
    void returnsNotFoundForUnownedProperty() throws Exception {
        UUID otherPropertyId = UUID.fromString("99999999-9999-9999-9999-999999999999");
        UUID categoryId = UUID.fromString("11111111-2222-3333-4444-555555555555");

        when(searchService.search(principal.id(), otherPropertyId, categoryId, null))
                .thenThrow(new NotFoundException("Property was not found"));

        mockMvc.perform(get("/api/v1/technicians/search")
                        .param("propertyId", otherPropertyId.toString())
                        .param("categoryId", categoryId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
