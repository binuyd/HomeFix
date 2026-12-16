package lk.homefix.technician.web;

import jakarta.validation.Valid;
import lk.homefix.technician.dto.AdminTechnicianResponse;
import lk.homefix.technician.dto.RejectTechnicianRequest;
import lk.homefix.technician.service.TechnicianVerificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

/**
 * Admin-only endpoints for technician approval, rejection and suspension.
 */
@RestController
@RequestMapping("/api/v1/admin/technicians/{technicianId}")
@PreAuthorize("hasRole('ADMIN')")
public class TechnicianVerificationController {

    private final TechnicianVerificationService technicianVerificationService;

    /**
     * Creates the technician verification controller.
     *
     * @param technicianVerificationService administrator verification decisions
     */
    public TechnicianVerificationController(
            TechnicianVerificationService technicianVerificationService
    ) {
        this.technicianVerificationService = technicianVerificationService;
    }

    /**
     * Approves or reinstates a technician after the service validates allowed transitions.
     *
     * @param technicianId technician profile UUID
     * @return updated technician profile summary
     */
    @PostMapping("/approve")
    public AdminTechnicianResponse approve(@PathVariable("technicianId") UUID technicianId) {
        return technicianVerificationService.approve(technicianId);
    }

    /**
     * Rejects a pending technician application with a required reason.
     *
     * @param technicianId technician profile UUID
     * @param request rejection explanation
     * @return updated technician profile summary
     */
    @PostMapping("/reject")
    public AdminTechnicianResponse reject(
            @PathVariable("technicianId") UUID technicianId,
            @Valid @RequestBody RejectTechnicianRequest request
    ) {
        return technicianVerificationService.reject(technicianId, request);
    }

    /**
     * Suspends an approved technician from customer search.
     *
     * @param technicianId technician profile UUID
     * @return updated technician profile summary
     */
    @PostMapping("/suspend")
    public AdminTechnicianResponse suspend(@PathVariable("technicianId") UUID technicianId) {
        return technicianVerificationService.suspend(technicianId);
    }
}
