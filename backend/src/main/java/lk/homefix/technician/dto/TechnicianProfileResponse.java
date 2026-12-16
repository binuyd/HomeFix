package lk.homefix.technician.dto;

import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.VerificationStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Safe response representation of a technician's own profile.
 *
 * @param id technician profile UUID
 * @param displayName customer-facing profile name
 * @param bio professional summary, when provided
 * @param experienceYears years of relevant work experience
 * @param verificationStatus administrator review state
 * @param rejectionReason administrator explanation when rejected
 * @param approvedAt time of approval, when approved
 */
public record TechnicianProfileResponse(
        UUID id,
        String displayName,
        String bio,
        int experienceYears,
        VerificationStatus verificationStatus,
        String rejectionReason,
        Instant approvedAt
) {

    /**
     * Maps a persisted technician profile to its API representation.
     *
     * @param profile persisted technician profile
     * @return profile fields safe for the owning technician
     */
    public static TechnicianProfileResponse from(TechnicianProfile profile) {
        return new TechnicianProfileResponse(
                profile.getId(),
                profile.getDisplayName(),
                profile.getBio(),
                profile.getExperienceYears(),
                profile.getVerificationStatus(),
                profile.getRejectionReason(),
                profile.getApprovedAt()
        );
    }
}
