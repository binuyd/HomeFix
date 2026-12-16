package lk.homefix.technician.web;

import jakarta.validation.Valid;
import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.technician.dto.TechnicianServiceAreaResponse;
import lk.homefix.technician.dto.UpsertTechnicianServiceAreaRequest;
import lk.homefix.technician.service.TechnicianServiceAreaService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;

/**
 * Owner-only HTTP endpoints for technician service areas.
 */
@RestController
@RequestMapping("/api/v1/technicians/me/service-areas")
@PreAuthorize("hasRole('TECHNICIAN')")
public class TechnicianServiceAreaController {

    private final TechnicianServiceAreaService technicianServiceAreaService;

    /**
     * Creates the service-area controller.
     *
     * @param technicianServiceAreaService owner-scoped area operations
     */
    public TechnicianServiceAreaController(
            TechnicianServiceAreaService technicianServiceAreaService
    ) {
        this.technicianServiceAreaService = technicianServiceAreaService;
    }

    /**
     * Lists areas for the authenticated technician.
     *
     * @param principal validated JWT account principal
     * @return owned service areas, including exact coordinates for map editing
     */
    @GetMapping
    public List<TechnicianServiceAreaResponse> listMe(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return technicianServiceAreaService.listOwnAreas(principal.id());
    }

    /**
     * Creates a service area for the authenticated technician.
     *
     * @param principal validated JWT account principal
     * @param request validated service-area fields
     * @return created area with HTTP 201
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TechnicianServiceAreaResponse createMe(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody UpsertTechnicianServiceAreaRequest request
    ) {
        return technicianServiceAreaService.createOwnArea(principal.id(), request);
    }

    /**
     * Replaces an owned service area's editable fields.
     *
     * @param principal validated JWT account principal
     * @param areaId service-area UUID
     * @param request validated replacement fields
     * @return updated owner-only service-area representation
     */
    @PutMapping("/{areaId}")
    public TechnicianServiceAreaResponse updateMe(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID areaId,
            @Valid @RequestBody UpsertTechnicianServiceAreaRequest request
    ) {
        return technicianServiceAreaService.updateOwnArea(principal.id(), areaId, request);
    }

    /**
     * Deletes an area owned by the authenticated technician.
     *
     * @param principal validated JWT account principal
     * @param areaId service-area UUID
     */
    @DeleteMapping("/{areaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMe(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID areaId
    ) {
        technicianServiceAreaService.deleteOwnArea(principal.id(), areaId);
    }
}
