package lk.homefix.technician.repo;

import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for technician profile records.
 */
public interface TechnicianProfileRepository extends JpaRepository<TechnicianProfile, UUID> {

    /**
     * Finds the profile belonging to an authenticated user account.
     *
     * @param userId UUID of the technician account
     * @return matching technician profile, if one has been created
     */
    Optional<TechnicianProfile> findByUserId(UUID userId);

    /**
     * Finds a technician profile only when it is in the requested verification state.
     *
     * @param id technician profile UUID
     * @param verificationStatus required profile state
     * @return matching profile, if it exists in that state
     */
    Optional<TechnicianProfile> findByIdAndVerificationStatus(
            UUID id,
            VerificationStatus verificationStatus
    );

    /**
     * Lists profiles in one verification state, newest first for administrator review.
     *
     * @param verificationStatus state to filter by
     * @return profiles with the requested state
     */
    List<TechnicianProfile> findByVerificationStatusOrderByCreatedAtDesc(
            VerificationStatus verificationStatus
    );

    /**
     * Lists all technician profiles, newest first for administrator review.
     *
     * @return all technician profiles in reverse creation order
     */
    List<TechnicianProfile> findAllByOrderByCreatedAtDesc();

    /**
     * Loads profiles matching the supplied UUIDs and required verification status.
     *
     * @param ids technician profile UUIDs
     * @param verificationStatus required verification status (typically {@code APPROVED})
     * @return matching profiles
     */
    List<TechnicianProfile> findAllByIdInAndVerificationStatus(
            Collection<UUID> ids,
            VerificationStatus verificationStatus
    );
}
