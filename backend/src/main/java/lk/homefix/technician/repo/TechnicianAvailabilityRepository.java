package lk.homefix.technician.repo;

import lk.homefix.technician.domain.TechnicianAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

/**
 * Persistence operations for recurring technician availability windows.
 */
public interface TechnicianAvailabilityRepository
        extends JpaRepository<TechnicianAvailability, UUID> {

    /**
     * Removes all existing weekly windows for one technician profile.
     *
     * @param technicianId UUID of the technician profile whose schedule is replaced
     */
    void deleteAllByTechnicianId(UUID technicianId);
}
