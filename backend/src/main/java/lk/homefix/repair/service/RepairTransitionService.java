package lk.homefix.repair.service;

import lk.homefix.audit.service.AuditService;
import lk.homefix.common.exception.ConflictException;
import lk.homefix.repair.domain.RepairRequest;
import lk.homefix.repair.domain.RepairStatus;
import lk.homefix.repair.repo.RepairRequestRepository;
import lk.homefix.user.domain.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Single state-machine gateway for all {@link RepairRequest} status transitions.
 *
 * <p>Every lifecycle change must pass through {@link #transition} so state-machine
 * rules are enforced in one place and every transition is recorded in the
 * immutable audit trail.</p>
 */
@Service
public class RepairTransitionService {

    private static final String EVENT_TYPE = "REPAIR_REQUEST_TRANSITION";

    private final RepairRequestRepository repairRequestRepository;
    private final AuditService auditService;

    /**
     * Creates the transition gateway with repair persistence and audit recording.
     *
     * @param repairRequestRepository repair request persistence port
     * @param auditService append-only audit trail service
     */
    public RepairTransitionService(
            RepairRequestRepository repairRequestRepository,
            AuditService auditService
    ) {
        this.repairRequestRepository = repairRequestRepository;
        this.auditService = auditService;
    }

    /**
     * Transitions a repair request to {@code targetStatus} without extra detail metadata.
     *
     * @param request repair request to transition
     * @param targetStatus requested next status
     * @param actorUserId UUID of the user triggering the transition
     * @param actorRole role of the acting user
     * @return saved repair request in the new status
     * @throws ConflictException if the state machine rejects the transition
     */
    @Transactional
    public RepairRequest transition(
            RepairRequest request,
            RepairStatus targetStatus,
            UUID actorUserId,
            Role actorRole
    ) {
        return transition(request, targetStatus, actorUserId, actorRole, null);
    }

    /**
     * Validates and applies a {@link RepairRequest} status transition and records an audit event.
     *
     * @param request repair request to transition
     * @param targetStatus requested next status
     * @param actorUserId UUID of the user triggering the transition
     * @param actorRole role of the acting user
     * @param details optional structured metadata for the audit log (must not contain secrets)
     * @return saved repair request in the new status
     * @throws ConflictException if {@link RepairStatus#canTransitionTo} returns {@code false}
     */
    @Transactional
    public RepairRequest transition(
            RepairRequest request,
            RepairStatus targetStatus,
            UUID actorUserId,
            Role actorRole,
            Map<String, ?> details
    ) {
        Objects.requireNonNull(request, "request is required");
        Objects.requireNonNull(targetStatus, "targetStatus is required");

        RepairStatus currentStatus = request.getStatus();
        // Enforce state-machine rules in one place before persisting or auditing.
        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new ConflictException(
                    "Cannot transition repair request from " + currentStatus + " to " + targetStatus
            );
        }

        request.setStatus(targetStatus);
        RepairRequest saved = repairRequestRepository.save(request);

        // Record the transition in the same transaction so status and audit history stay consistent.
        auditService.record(
                saved.getId(),
                actorUserId,
                actorRole,
                EVENT_TYPE,
                currentStatus.name(),
                targetStatus.name(),
                details
        );
        return saved;
    }
}
