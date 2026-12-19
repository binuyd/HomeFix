package lk.homefix.repair.repo;

import lk.homefix.repair.domain.RepairRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for {@link RepairRequest} records.
 */
public interface RepairRequestRepository extends JpaRepository<RepairRequest, UUID> {

    /**
     * Lists all repair requests created by a customer, newest first.
     *
     * @param customerId customer account UUID
     * @return customer's repair requests
     */
    List<RepairRequest> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    /**
     * Lists all repair requests addressed to a specific technician, newest first.
     *
     * @param technicianId technician profile UUID
     * @return technician's repair requests
     */
    List<RepairRequest> findAllByTechnicianIdOrderByCreatedAtDesc(UUID technicianId);

    /**
     * Finds a repair request only when owned by the supplied customer.
     *
     * @param id repair request UUID
     * @param customerId customer account UUID
     * @return matching owned repair request, if present
     */
    Optional<RepairRequest> findByIdAndCustomerId(UUID id, UUID customerId);

    /**
     * Finds a repair request only when addressed to the supplied technician profile.
     *
     * @param id repair request UUID
     * @param technicianId technician profile UUID
     * @return matching assigned repair request, if present
     */
    Optional<RepairRequest> findByIdAndTechnicianId(UUID id, UUID technicianId);
}
