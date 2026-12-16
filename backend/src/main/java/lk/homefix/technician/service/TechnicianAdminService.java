package lk.homefix.technician.service;

import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.dto.AdminTechnicianResponse;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/**
 * Administrator read operations for technician onboarding and verification.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
public class TechnicianAdminService {

    private final TechnicianProfileRepository technicianProfileRepository;

    /**
     * Creates the administrator technician service.
     *
     * @param technicianProfileRepository technician profile persistence port
     */
    public TechnicianAdminService(TechnicianProfileRepository technicianProfileRepository) {
        this.technicianProfileRepository = technicianProfileRepository;
    }

    /**
     * Lists technician profiles, optionally filtered by verification state.
     *
     * @param status optional verification-state filter
     * @return profile summaries ordered newest first
     */
    @Transactional(readOnly = true)
    public List<AdminTechnicianResponse> listTechnicians(VerificationStatus status) {
        List<TechnicianProfile> profiles = status == null
                ? technicianProfileRepository.findAllByOrderByCreatedAtDesc()
                : technicianProfileRepository.findByVerificationStatusOrderByCreatedAtDesc(status);
        return profiles.stream()
                .map(AdminTechnicianResponse::from)
                .toList();
    }
}
