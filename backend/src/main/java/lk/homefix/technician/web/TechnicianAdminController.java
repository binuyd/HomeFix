package lk.homefix.technician.web;

import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.dto.AdminTechnicianResponse;
import lk.homefix.technician.service.TechnicianAdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/**
 * Admin-only endpoints for reviewing technician registrations.
 */
@RestController
@RequestMapping("/api/v1/admin/technicians")
@PreAuthorize("hasRole('ADMIN')")
public class TechnicianAdminController {

    private final TechnicianAdminService technicianAdminService;

    /**
     * Creates the administrator technician controller.
     *
     * @param technicianAdminService administrator technician read operations
     */
    public TechnicianAdminController(TechnicianAdminService technicianAdminService) {
        this.technicianAdminService = technicianAdminService;
    }

    /**
     * Lists technicians with an optional verification-state filter.
     *
     * @param status optional profile status to filter by
     * @return admin-safe technician profile summaries
     */
    @GetMapping
    public List<AdminTechnicianResponse> list(
            @RequestParam(name = "status", required = false) VerificationStatus status
    ) {
        return technicianAdminService.listTechnicians(status);
    }
}
