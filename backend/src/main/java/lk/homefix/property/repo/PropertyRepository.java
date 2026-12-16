package lk.homefix.property.repo;

import lk.homefix.property.domain.Property;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for customer-owned properties.
 */
public interface PropertyRepository extends JpaRepository<Property, UUID> {

    /**
     * Lists properties belonging to one owner, newest first.
     *
     * @param ownerId account UUID of the property owner
     * @return owned properties in reverse creation order
     */
    List<Property> findAllByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

    /**
     * Finds a property only when it belongs to the supplied owner.
     *
     * @param id property UUID
     * @param ownerId account UUID of the expected owner
     * @return matching owned property, if present
     */
    Optional<Property> findByIdAndOwnerId(UUID id, UUID ownerId);
}
