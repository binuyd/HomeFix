package lk.homefix.technician.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.dto.PublicTechnicianResponse;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

/**
 * Reads customer-safe profiles for approved technicians.
 */
@Service
public class PublicTechnicianService {

    private final TechnicianProfileRepository technicianProfileRepository;

    /**
     * Creates the public technician profile reader.
     *
     * @param technicianProfileRepository technician profile persistence port
     */
    public PublicTechnicianService(TechnicianProfileRepository technicianProfileRepository) {
        this.technicianProfileRepository = technicianProfileRepository;
    }

    /**
     * Returns an approved technician's public-safe profile.
     *
     * <p>Filtering in the repository prevents pending, rejected or suspended profiles
     * from being exposed through a guessed profile UUID.</p>
     *
     * @param technicianId technician profile UUID
     * @return public-safe approved profile
     * @throws NotFoundException if the profile is missing or not approved
     */
    @Transactional(readOnly = true)
    public PublicTechnicianResponse getApprovedProfile(UUID technicianId) {
        return technicianProfileRepository
                .findByIdAndVerificationStatus(technicianId, VerificationStatus.APPROVED)
                .map(PublicTechnicianResponse::from)
                .orElseThrow(() -> new NotFoundException("Technician profile was not found"));
    }
}
