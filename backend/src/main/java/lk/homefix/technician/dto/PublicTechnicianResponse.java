package lk.homefix.technician.dto;

import lk.homefix.technician.domain.TechnicianProfile;
import java.util.UUID;

/**
 * Public-safe profile for an approved technician.
 *
 * <p>Only customer-facing profile information is returned. Account data,
 * service-area coordinates and verification documents are kept private.</p>
 *
 * @param id technician profile UUID
 * @param displayName customer-facing profile name
 * @param bio professional summary, when provided
 * @param experienceYears years of relevant work experience
 * @param verified true because unapproved profiles are not returned
 */
public record PublicTechnicianResponse(
        UUID id,
        String displayName,
        String bio,
        int experienceYears,
        boolean verified
) {

    /**
     * Maps an approved profile to its public-safe representation.
     *
     * @param profile approved technician profile
     * @return customer-safe profile details
     */
    public static PublicTechnicianResponse from(TechnicianProfile profile) {
        return new PublicTechnicianResponse(
                profile.getId(),
                profile.getDisplayName(),
                profile.getBio(),
                profile.getExperienceYears(),
                true
        );
    }
}
