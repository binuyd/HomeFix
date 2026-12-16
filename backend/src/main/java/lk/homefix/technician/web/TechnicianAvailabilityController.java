package lk.homefix.technician.web;

import jakarta.validation.Valid;
import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.technician.dto.TechnicianAvailabilityResponse;
import lk.homefix.technician.dto.UpsertTechnicianAvailabilityRequest;
import lk.homefix.technician.service.TechnicianAvailabilityService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/**
 * Owner-only endpoint for replacing a technician's weekly availability.
 */
@RestController
@RequestMapping("/api/v1/technicians/me/availability")
@PreAuthorize("hasRole('TECHNICIAN')")
public class TechnicianAvailabilityController {

    private final TechnicianAvailabilityService technicianAvailabilityService;

    /**
     * Creates the weekly availability controller.
     *
     * @param technicianAvailabilityService owner-scoped schedule operations
     */
    public TechnicianAvailabilityController(
            TechnicianAvailabilityService technicianAvailabilityService
    ) {
        this.technicianAvailabilityService = technicianAvailabilityService;
    }

    /**
     * Replaces the authenticated technician's complete weekly schedule.
     *
     * @param principal validated JWT account principal
     * @param request replacement schedule windows
     * @return saved schedule in weekday and start-time order
     */
    @PutMapping
    public List<TechnicianAvailabilityResponse> replaceMe(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody UpsertTechnicianAvailabilityRequest request
    ) {
        return technicianAvailabilityService.replaceOwnAvailability(principal.id(), request);
    }
}
