package lk.homefix.audit.repo;

import lk.homefix.audit.domain.AuditEvent;
import org.springframework.data.repository.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Append-only persistence port for {@link AuditEvent}.
 *
 * <p>Extends Spring Data's marker {@link Repository} instead of {@code JpaRepository} so
 * delete and bulk-mutation methods are intentionally not exposed.</p>
 */
public interface AuditEventRepository extends Repository<AuditEvent, UUID> {

    /**
     * Persists a new audit event.
     *
     * @param event immutable audit event to store
     * @return saved audit event with generated identifier and timestamp
     */
    AuditEvent save(AuditEvent event);

    /**
     * Finds a single audit event by its identifier.
     *
     * @param id audit event UUID
     * @return matching audit event, if present
     */
    Optional<AuditEvent> findById(UUID id);

    /**
     * Lists all audit events for a repair request in chronological order.
     *
     * @param repairRequestId repair request UUID
     * @return chronological audit timeline for the request
     */
    List<AuditEvent> findAllByRepairRequestIdOrderByCreatedAtAsc(UUID repairRequestId);

    /**
     * Lists all audit events triggered by a specific user, newest first.
     *
     * @param actorUserId actor user UUID
     * @return reverse-chronological audit events for the actor
     */
    List<AuditEvent> findAllByActorUserIdOrderByCreatedAtDesc(UUID actorUserId);
}
