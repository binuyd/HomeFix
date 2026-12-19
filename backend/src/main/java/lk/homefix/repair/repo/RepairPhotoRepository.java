package lk.homefix.repair.repo;

import lk.homefix.repair.domain.RepairPhoto;
import lk.homefix.repair.domain.RepairPhotoKind;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

/**
 * Persistence operations for {@link RepairPhoto} evidence records.
 */
public interface RepairPhotoRepository extends JpaRepository<RepairPhoto, UUID> {

    /**
     * Lists all photos attached to a repair request in chronological order.
     *
     * @param repairRequestId repair request UUID
     * @return chronological photos for the request
     */
    List<RepairPhoto> findAllByRepairRequestIdOrderByCreatedAtAsc(UUID repairRequestId);

    /**
     * Counts photos of a specific kind attached to a repair request (used for completion guards).
     *
     * @param repairRequestId repair request UUID
     * @param kind photo classification ({@code REQUEST}, {@code BEFORE}, or {@code AFTER})
     * @return number of matching photos
     */
    long countByRepairRequestIdAndKind(UUID repairRequestId, RepairPhotoKind kind);
}
