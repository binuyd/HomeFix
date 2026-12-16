package lk.homefix.catalog.repo;

import lk.homefix.catalog.domain.ServiceCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for the admin-managed service-category catalog.
 */
public interface ServiceCategoryRepository extends JpaRepository<ServiceCategory, UUID> {

    /**
     * Finds a category by its unique display name.
     *
     * @param name exact category name
     * @return matching category if present
     */
    Optional<ServiceCategory> findByName(String name);

    /**
     * Checks whether a category name is already in use.
     *
     * @param name category name
     * @return true when the name exists
     */
    boolean existsByName(String name);

    /**
     * Checks for a name match ignoring letter case and surrounding case differences.
     *
     * @param name category name
     * @return true when a case-insensitive name exists
     */
    boolean existsByNameIgnoreCase(String name);

    /**
     * Lists categories available for new repair requests in deterministic name order.
     *
     * @return active categories ordered by name
     */
    List<ServiceCategory> findByActiveTrueOrderByNameAsc();
}
