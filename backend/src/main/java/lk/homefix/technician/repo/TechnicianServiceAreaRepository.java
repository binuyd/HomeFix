package lk.homefix.technician.repo;

import lk.homefix.technician.domain.TechnicianServiceArea;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for technician-declared service areas.
 */
public interface TechnicianServiceAreaRepository
        extends JpaRepository<TechnicianServiceArea, UUID> {

    /**
     * Lists a profile's service areas in stable label order.
     *
     * @param technicianId technician profile UUID
     * @return service areas sorted by label
     */
    List<TechnicianServiceArea> findAllByTechnicianIdOrderByLabelAsc(UUID technicianId);

    /**
     * Finds an area only when it belongs to the requested technician profile.
     *
     * @param id service-area UUID
     * @param technicianId technician profile UUID
     * @return matching owned area, if present
     */
    Optional<TechnicianServiceArea> findByIdAndTechnicianId(UUID id, UUID technicianId);
}
