package lk.homefix.technician.web;

import jakarta.validation.Valid;
import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.technician.dto.TechnicianProfileResponse;
import lk.homefix.technician.dto.UpsertTechnicianProfileRequest;
import lk.homefix.technician.service.TechnicianProfileService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP endpoints for the authenticated technician's own profile.
 */
@RestController
@RequestMapping("/api/v1/technicians/me")
@PreAuthorize("hasRole('TECHNICIAN')")
public class TechnicianProfileController {

    private final TechnicianProfileService technicianProfileService;

    /**
     * Creates the technician profile controller.
     *
     * @param technicianProfileService own-profile operations
     */
    public TechnicianProfileController(TechnicianProfileService technicianProfileService) {
        this.technicianProfileService = technicianProfileService;
    }

    /**
     * Returns the authenticated technician's profile.
     *
     * @param principal validated JWT account principal
     * @return current technician profile
     */
    @GetMapping
    public TechnicianProfileResponse getMe(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return technicianProfileService.getOwnProfile(principal.id());
    }

    /**
     * Creates or updates the authenticated technician's profile.
     *
     * @param principal validated JWT account principal
     * @param request validated editable profile fields
     * @return saved profile, initially pending administrator review
     */
    @PutMapping
    public TechnicianProfileResponse putMe(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody UpsertTechnicianProfileRequest request
    ) {
        return technicianProfileService.saveOwnProfile(principal.id(), request);
    }
}
