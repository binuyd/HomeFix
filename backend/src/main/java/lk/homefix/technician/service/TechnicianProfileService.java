package lk.homefix.technician.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.dto.TechnicianProfileResponse;
import lk.homefix.technician.dto.UpsertTechnicianProfileRequest;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

/**
 * Own-profile operations for technician onboarding.
 */
@Service
@PreAuthorize("hasRole('TECHNICIAN')")
public class TechnicianProfileService {

    private final TechnicianProfileRepository technicianProfileRepository;

    /**
     * Creates technician profile operations.
     *
     * @param technicianProfileRepository technician profile persistence port
     */
    public TechnicianProfileService(TechnicianProfileRepository technicianProfileRepository) {
        this.technicianProfileRepository = technicianProfileRepository;
    }

    /**
     * Returns the profile owned by the authenticated account.
     *
     * @param userId account UUID from the validated JWT principal
     * @return the technician's profile
     * @throws NotFoundException if the account has not saved a profile
     */
    @Transactional(readOnly = true)
    public TechnicianProfileResponse getOwnProfile(UUID userId) {
        TechnicianProfile profile = technicianProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Technician profile was not found"));
        return TechnicianProfileResponse.from(profile);
    }

    /**
     * Creates or updates editable fields on the authenticated technician's profile.
     *
     * <p>A new profile starts as {@code PENDING}. Existing verification state and
     * administrator review fields are preserved when profile details are edited.</p>
     *
     * @param userId account UUID from the validated JWT principal
     * @param request validated editable profile fields
     * @return saved technician profile
     */
    @Transactional
    public TechnicianProfileResponse saveOwnProfile(
            UUID userId,
            UpsertTechnicianProfileRequest request
    ) {
        TechnicianProfile profile = technicianProfileRepository.findByUserId(userId)
                .orElseGet(() -> new TechnicianProfile(
                        userId,
                        request.displayName().trim(),
                        normalizeBio(request.bio()),
                        request.experienceYears()
                ));

        profile.setDisplayName(request.displayName().trim());
        profile.setBio(normalizeBio(request.bio()));
        profile.setExperienceYears(request.experienceYears());
        return TechnicianProfileResponse.from(technicianProfileRepository.save(profile));
    }

    private String normalizeBio(String bio) {
        if (bio == null || bio.isBlank()) {
            return null;
        }
        return bio.trim();
    }
}
