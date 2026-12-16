package lk.homefix.technician.web;

import lk.homefix.technician.dto.PublicTechnicianResponse;
import lk.homefix.technician.service.PublicTechnicianService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

/**
 * HTTP endpoint for safe profile details about an approved technician.
 */
@RestController
@RequestMapping("/api/v1/technicians")
public class PublicTechnicianController {

    private final PublicTechnicianService publicTechnicianService;

    /**
     * Creates the public technician controller.
     *
     * @param publicTechnicianService approved technician profile reader
     */
    public PublicTechnicianController(PublicTechnicianService publicTechnicianService) {
        this.publicTechnicianService = publicTechnicianService;
    }

    /**
     * Returns public-safe details for one approved technician.
     *
     * @param technicianId technician profile UUID
     * @return customer-safe profile without coordinates or private documents
     */
    @GetMapping("/{technicianId}")
    public PublicTechnicianResponse getProfile(
            @PathVariable("technicianId") UUID technicianId
    ) {
        return publicTechnicianService.getApprovedProfile(technicianId);
    }
}
