package lk.homefix.technician.dto;

import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.VerificationStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Technician profile summary for administrator verification queues.
 *
 * <p>This response excludes account contact data, service-area coordinates and
 * verification-document storage keys.</p>
 *
 * @param id technician profile UUID used by subsequent admin actions
 * @param displayName customer-facing profile name
 * @param bio professional summary, when provided
 * @param experienceYears years of relevant work experience
 * @param verificationStatus administrator review state
 * @param rejectionReason administrator explanation when rejected
 * @param approvedAt time of approval, when approved
 */
public record AdminTechnicianResponse(
        UUID id,
        String displayName,
        String bio,
        int experienceYears,
        VerificationStatus verificationStatus,
        String rejectionReason,
        Instant approvedAt
) {

    /**
     * Maps a technician profile to its admin queue representation.
     *
     * @param profile persisted technician profile
     * @return administrator profile summary without private document or location data
     */
    public static AdminTechnicianResponse from(TechnicianProfile profile) {
        return new AdminTechnicianResponse(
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
