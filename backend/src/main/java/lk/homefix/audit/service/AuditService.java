package lk.homefix.audit.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.homefix.audit.domain.AuditEvent;
import lk.homefix.audit.repo.AuditEventRepository;
import lk.homefix.user.domain.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Records immutable {@link AuditEvent} entries for every significant action in HomeFix.
 *
 * <p>All state-changing services must call {@code AuditService.record(...)} within the same
 * transaction for:</p>
 * <ul>
 *   <li>Every {@code RepairRequest} state transition (submitted, quoted, approved, scheduled,
 *       started, completed, reopened, cancelled, declined, closed)</li>
 *   <li>Quotation decisions (sent, approved, rejected, superseded)</li>
 *   <li>Change order proposals and customer decisions (proposed, approved, rejected, cancelled)</li>
 *   <li>Appointment proposals, confirmations, reschedules, and cancellations</li>
 *   <li>Job-code verifications (both successful verifications and failed attempts / lockouts)</li>
 *   <li>Repair photo uploads (request, before, after)</li>
 *   <li>Cash payment steps (technician declaration, customer confirmation/dispute, receipt
 *       generation, admin dispute resolution)</li>
 *   <li>Administrator decisions (technician approval/rejection/suspension, complaint resolution)</li>
 *   <li>Optional AI recommendation requests ({@code AI_RECOMMENDATION})</li>
 * </ul>
 */
@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;
    private final ObjectMapper objectMapper;

    /**
     * Creates the audit service with the append-only repository and JSON mapper.
     *
     * @param auditEventRepository append-only persistence port for audit events
     * @param objectMapper JSON serializer for structured event details
     */
    public AuditService(AuditEventRepository auditEventRepository, ObjectMapper objectMapper) {
        this.auditEventRepository = auditEventRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Appends an immutable audit event with structured details serialized to JSON.
     *
     * @param repairRequestId optional linked repair request UUID
     * @param actorUserId UUID of the user performing the action
     * @param actorRole role of the acting user
     * @param eventType canonical event type name
     * @param fromStatus optional previous status
     * @param toStatus optional new status
     * @param details optional key-value details to serialize as JSON (must never contain secrets)
     * @return persisted immutable audit event
     */
    @Transactional
    public AuditEvent record(
            UUID repairRequestId,
            UUID actorUserId,
            Role actorRole,
            String eventType,
            String fromStatus,
            String toStatus,
            Map<String, ?> details
    ) {
        String detailsJson = serializeDetails(details);
        return record(repairRequestId, actorUserId, actorRole, eventType, fromStatus, toStatus, detailsJson);
    }

    /**
     * Appends an immutable audit event with an optional pre-serialized JSON details string.
     *
     * @param repairRequestId optional linked repair request UUID
     * @param actorUserId UUID of the user performing the action
     * @param actorRole role of the acting user
     * @param eventType canonical event type name
     * @param fromStatus optional previous status
     * @param toStatus optional new status
     * @param detailsJson optional JSON details string (must never contain secrets)
     * @return persisted immutable audit event
     */
    @Transactional
    public AuditEvent record(
            UUID repairRequestId,
            UUID actorUserId,
            Role actorRole,
            String eventType,
            String fromStatus,
            String toStatus,
            String detailsJson
    ) {
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(actorRole, "actorRole is required");
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("eventType is required");
        }

        AuditEvent event = new AuditEvent(
                repairRequestId,
                actorUserId,
                actorRole,
                eventType.trim(),
                fromStatus,
                toStatus,
                detailsJson
        );
        return auditEventRepository.save(event);
    }

    /**
     * Lists all audit events for a repair request in chronological order.
     *
     * @param repairRequestId repair request UUID
     * @return chronological audit timeline
     */
    @Transactional(readOnly = true)
    public List<AuditEvent> listForRequest(UUID repairRequestId) {
        return auditEventRepository.findAllByRepairRequestIdOrderByCreatedAtAsc(repairRequestId);
    }

    private String serializeDetails(Map<String, ?> details) {
        if (details == null || details.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(details);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Could not serialize audit event details", exception);
        }
    }
}
