package lk.homefix.technician.repo;

import lk.homefix.technician.domain.TechnicianProfile;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
