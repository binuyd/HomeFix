package lk.homefix.property.web;

import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.property.dto.PropertyResponse;
import lk.homefix.property.dto.UpsertPropertyRequest;
import lk.homefix.property.service.PropertyService;
import lk.homefix.user.domain.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises customer property HTTP routes and principal-to-owner binding.
 */
@ExtendWith(MockitoExtension.class)
class PropertyControllerTest {

    @Mock
    private PropertyService propertyService;

    private MockMvc mockMvc;
    private AuthenticatedUser principal;

    /**
     * Builds MVC with the authenticated principal resolver and shared error advice.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new PropertyController(propertyService))
                .setControllerAdvice(new RestExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        principal = new AuthenticatedUser(
                UUID.fromString("2f369ede-2e3d-41aa-bda6-f86a28cfe40d"),
                "property@example.test",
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
     * Clears thread-local test authentication after each request scenario.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Creates a property using the principal account UUID and validates request data.
     */
    @Test
    @DisplayName("POST properties creates a property for the authenticated customer")
    void createsPropertyForPrincipal() throws Exception {
        UUID propertyId = UUID.fromString("af8ec8fc-d895-47be-95df-38a224d558bb");
        when(propertyService.createOwnProperty(eq(principal.id()), any(UpsertPropertyRequest.class)))
                .thenReturn(new PropertyResponse(
                        propertyId,
                        "Home",
                        "1 Main Street",
                        "Colombo",
                        "Colombo",
                        6.9271,
                        79.8612,
                        "HOUSE",
                        null
                ));

        mockMvc.perform(post("/api/v1/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Home","addressLine":"1 Main Street","city":"Colombo","district":"Colombo","latitude":6.9271,"longitude":79.8612,"propertyType":"HOUSE"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(propertyId.toString()))
                .andExpect(jsonPath("$.latitude").value(6.9271));

        verify(propertyService).createOwnProperty(eq(principal.id()), any(UpsertPropertyRequest.class));
    }

    /**
     * Lists only the property rows selected by the authenticated account ID.
     */
    @Test
    @DisplayName("GET properties lists the authenticated customer's properties")
    void listsPropertiesForPrincipal() throws Exception {
        when(propertyService.listOwnProperties(principal.id())).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/properties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(propertyService).listOwnProperties(principal.id());
    }

    /**
     * Rejects blank property labels and out-of-range map-pin coordinates.
     */
    @Test
    @DisplayName("POST properties rejects invalid labels and coordinates")
    void rejectsInvalidPropertyRequest() throws Exception {
        mockMvc.perform(post("/api/v1/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" ","addressLine":"1 Main Street","city":"Colombo","district":"Colombo","latitude":91,"longitude":181,"propertyType":"HOUSE"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    /**
     * Resolves the requested property through the authenticated customer's owner-scoped service method.
     */
    @Test
    @DisplayName("GET property item passes path ID and principal owner ID to service")
    void getsOwnedProperty() throws Exception {
        UUID propertyId = UUID.fromString("af8ec8fc-d895-47be-95df-38a224d558bb");
        when(propertyService.getOwnProperty(principal.id(), propertyId)).thenReturn(new PropertyResponse(
                propertyId, "Home", "1 Main Street", "Colombo", "Colombo", 6.9271, 79.8612, "HOUSE", null
        ));

        mockMvc.perform(get("/api/v1/properties/{propertyId}", propertyId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(propertyId.toString()));

        verify(propertyService).getOwnProperty(principal.id(), propertyId);
    }

    /**
     * Validates update input and forwards the path property ID with the principal owner ID.
     */
    @Test
    @DisplayName("PUT property item updates through the owner-scoped service method")
    void updatesOwnedProperty() throws Exception {
        UUID propertyId = UUID.fromString("af8ec8fc-d895-47be-95df-38a224d558bb");
        when(propertyService.updateOwnProperty(eq(principal.id()), eq(propertyId), any(UpsertPropertyRequest.class)))
                .thenReturn(new PropertyResponse(
                        propertyId, "Updated", "2 Main Street", "Colombo", "Colombo", 6.9271, 79.8612,
                        "HOUSE", null
                ));

        mockMvc.perform(put("/api/v1/properties/{propertyId}", propertyId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Updated","addressLine":"2 Main Street","city":"Colombo","district":"Colombo","latitude":6.9271,"longitude":79.8612,"propertyType":"HOUSE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated"));

        verify(propertyService).updateOwnProperty(eq(principal.id()), eq(propertyId), any(UpsertPropertyRequest.class));
    }

    /**
     * Returns no content after delegating deletion with both the path ID and authenticated owner ID.
     */
    @Test
    @DisplayName("DELETE property item delegates an owner-scoped delete and returns no content")
    void deletesOwnedProperty() throws Exception {
        UUID propertyId = UUID.fromString("af8ec8fc-d895-47be-95df-38a224d558bb");

        mockMvc.perform(delete("/api/v1/properties/{propertyId}", propertyId))
                .andExpect(status().isNoContent());

        verify(propertyService).deleteOwnProperty(principal.id(), propertyId);
    }
}
