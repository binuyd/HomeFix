package lk.homefix.technician.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lk.homefix.common.BaseEntity;
import java.time.Instant;
import java.util.UUID;

/**
 * Technician-owned public profile and administrator verification data.
 *
 * <p>The user identifier is stored as a UUID rather than a JPA association so
 * the technician module does not depend on the user module's entity.</p>
 */
@Entity
@Table(name = "technician_profile")
public class TechnicianProfile extends BaseEntity {

    @Column(name = "user_id", nullable = false, unique = true, updatable = false)
    private UUID userId;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Column(name = "bio", columnDefinition = "TEXT")
    private String bio;

    @Column(name = "experience_years", nullable = false)
    private int experienceYears;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 32)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "approved_at")
    private Instant approvedAt;

    /**
     * Creates an empty profile for JPA.
     */
    protected TechnicianProfile() {
    }

    /**
     * Creates a profile that awaits administrator verification.
     *
     * @param userId UUID of the owning technician account
     * @param displayName public name shown to customers
     * @param bio optional technician biography
     * @param experienceYears years of relevant experience
     */
    public TechnicianProfile(UUID userId, String displayName, String bio, int experienceYears) {
        this.userId = userId;
        this.displayName = displayName;
        this.bio = bio;
        this.experienceYears = experienceYears;
        this.verificationStatus = VerificationStatus.PENDING;
    }

    /**
     * Returns the owning account UUID without crossing the user module's entity boundary.
     *
     * @return owning technician account UUID
     */
    public UUID getUserId() {
        return userId;
    }

    /**
     * Returns the name shown to customers.
     *
     * @return public technician display name
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Replaces the public technician display name.
     *
     * @param displayName new display name
     */
    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Returns the optional technician biography.
     *
     * @return biography, or null when not provided
     */
    public String getBio() {
        return bio;
    }

    /**
     * Replaces the optional technician biography.
     *
     * @param bio new biography, or null to clear it
     */
    public void setBio(String bio) {
        this.bio = bio;
    }

    /**
     * Returns the technician's relevant experience in whole years.
     *
     * @return years of experience
     */
    public int getExperienceYears() {
        return experienceYears;
    }

    /**
     * Updates the technician's relevant experience in whole years.
     *
     * @param experienceYears years of experience
     */
    public void setExperienceYears(int experienceYears) {
        this.experienceYears = experienceYears;
    }

    /**
     * Returns the current administrator verification state.
     *
     * @return technician verification status
     */
    public VerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    /**
     * Updates the stored verification state.
     *
     * @param verificationStatus new status; transition validation is handled by the state machine
     */
    public void setVerificationStatus(VerificationStatus verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    /**
     * Returns the administrator's reason when the profile was rejected.
     *
     * @return rejection explanation, or null when none is recorded
     */
    public String getRejectionReason() {
        return rejectionReason;
    }

    /**
     * Records or clears the administrator's rejection explanation.
     *
     * @param rejectionReason explanation, or null when none is recorded
     */
    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    /**
     * Returns when an administrator approved this profile.
     *
     * @return approval instant, or null before approval
     */
    public Instant getApprovedAt() {
        return approvedAt;
    }

    /**
     * Records the administrator approval instant.
     *
     * @param approvedAt approval instant, or null when clearing approval data
     */
    public void setApprovedAt(Instant approvedAt) {
        this.approvedAt = approvedAt;
    }
}
