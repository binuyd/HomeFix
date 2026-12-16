package lk.homefix.technician.web;

import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.technician.dto.TechnicianServiceAreaResponse;
import lk.homefix.technician.dto.UpsertTechnicianServiceAreaRequest;
import lk.homefix.technician.service.TechnicianServiceAreaService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises technician service-area HTTP contracts and request validation.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianServiceAreaControllerTest {

    @Mock
    private TechnicianServiceAreaService technicianServiceAreaService;

    private MockMvc mockMvc;
    private AuthenticatedUser principal;

    /**
     * Builds MVC with the principal resolver and shared API error handler.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TechnicianServiceAreaController(technicianServiceAreaService))
                .setControllerAdvice(new RestExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        principal = new AuthenticatedUser(
                UUID.fromString("225da408-5a2f-4cf8-9002-14ea2c0b1526"),
                "areas@example.test",
                Role.TECHNICIAN
        );
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        principal,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_TECHNICIAN"))
                )
        );
    }

    /**
     * Clears the thread-local authentication after each request scenario.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Lists owner-only service areas with coordinates required to edit their map pins.
     */
    @Test
    @DisplayName("GET service areas returns the caller's saved map pins")
    void listsOwnAreasWithCoordinates() throws Exception {
        when(technicianServiceAreaService.listOwnAreas(principal.id())).thenReturn(List.of(
                new TechnicianServiceAreaResponse(
                        UUID.fromString("6bd43c2d-78c5-46ed-bdf6-6714986f5b11"),
                        "Colombo",
                        6.9271,
                        79.8612,
                        25.0
                )
        ));

        mockMvc.perform(get("/api/v1/technicians/me/service-areas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].label").value("Colombo"))
                .andExpect(jsonPath("$[0].baseLat").value(6.9271))
                .andExpect(jsonPath("$[0].baseLng").value(79.8612));

        verify(technicianServiceAreaService).listOwnAreas(principal.id());
    }

    /**
     * Creates a service area and rejects coordinates or radii outside valid bounds.
     */
    @Test
    @DisplayName("POST service area validates coordinate ranges and positive radius")
    void createsAreaAndRejectsInvalidValues() throws Exception {
        when(technicianServiceAreaService.createOwnArea(
                eq(principal.id()),
                any(UpsertTechnicianServiceAreaRequest.class)
        )).thenReturn(new TechnicianServiceAreaResponse(
                UUID.fromString("6bd43c2d-78c5-46ed-bdf6-6714986f5b11"),
                "Colombo",
                6.9271,
                79.8612,
                25.0
        ));

        mockMvc.perform(post("/api/v1/technicians/me/service-areas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"Colombo","baseLat":6.9271,"baseLng":79.8612,"radiusKm":25}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.radiusKm").value(25.0));

        mockMvc.perform(post("/api/v1/technicians/me/service-areas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"Invalid","baseLat":91,"baseLng":181,"radiusKm":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    /**
     * Routes update and delete to the area UUID under the authenticated technician.
     */
    @Test
    @DisplayName("PUT and DELETE service-area routes use the authenticated owner")
    void updatesAndDeletesArea() throws Exception {
        UUID areaId = UUID.fromString("6bd43c2d-78c5-46ed-bdf6-6714986f5b11");
        when(technicianServiceAreaService.updateOwnArea(
                eq(principal.id()),
                eq(areaId),
                any(UpsertTechnicianServiceAreaRequest.class)
        )).thenReturn(new TechnicianServiceAreaResponse(
                areaId, "Colombo", 6.9271, 79.8612, 25.0
        ));

        mockMvc.perform(put("/api/v1/technicians/me/service-areas/" + areaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"Colombo","baseLat":6.9271,"baseLng":79.8612,"radiusKm":25}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(areaId.toString()));

        mockMvc.perform(delete("/api/v1/technicians/me/service-areas/" + areaId))
                .andExpect(status().isNoContent());

        verify(technicianServiceAreaService).deleteOwnArea(principal.id(), areaId);
    }
}
