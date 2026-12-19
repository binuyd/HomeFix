package lk.homefix.audit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lk.homefix.user.domain.Role;
import java.time.Instant;
import java.util.UUID;

/**
 * Append-only audit trail entry recording an important system action or state transition.
 *
 * <p>Rows are immutable: no setters are exposed and the database trigger rejects updates
 * and deletes so historical evidence cannot be tampered with.</p>
 */
@Entity
@Table(name = "audit_event")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "repair_request_id", updatable = false)
    private UUID repairRequestId;

    @Column(name = "actor_user_id", nullable = false, updatable = false)
    private UUID actorUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "actor_role", nullable = false, updatable = false, length = 32)
    private Role actorRole;

    @Column(name = "event_type", nullable = false, updatable = false, length = 80)
    private String eventType;

    @Column(name = "from_status", updatable = false, length = 64)
    private String fromStatus;

    @Column(name = "to_status", updatable = false, length = 64)
    private String toStatus;

    @Column(name = "details_json", updatable = false, columnDefinition = "TEXT")
    private String detailsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Creates an empty audit event for JPA.
     */
    protected AuditEvent() {
    }

    /**
     * Creates an immutable audit event ready to be persisted.
     *
     * @param repairRequestId optional linked repair request UUID
     * @param actorUserId UUID of the user performing the action
     * @param actorRole role of the acting user
     * @param eventType canonical event name (e.g. {@code REPAIR_REQUEST_TRANSITION})
     * @param fromStatus optional previous state
     * @param toStatus optional new state
     * @param detailsJson optional JSON-encoded context details
     */
    public AuditEvent(
            UUID repairRequestId,
            UUID actorUserId,
            Role actorRole,
            String eventType,
            String fromStatus,
            String toStatus,
            String detailsJson
    ) {
        this.repairRequestId = repairRequestId;
        this.actorUserId = actorUserId;
        this.actorRole = actorRole;
        this.eventType = eventType;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.detailsJson = detailsJson;
    }

    /**
     * Assigns the UTC creation timestamp before initial persistence.
     */
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    /**
     * Returns the audit event UUID.
     *
     * @return generated UUID, or null before persistence
     */
    public UUID getId() {
        return id;
    }

    /**
     * Returns the optional linked repair request UUID.
     *
     * @return repair request UUID, or null if unrelated to a request
     */
    public UUID getRepairRequestId() {
        return repairRequestId;
    }

    /**
     * Returns the acting user's UUID.
     *
     * @return actor user UUID
     */
    public UUID getActorUserId() {
        return actorUserId;
    }

    /**
     * Returns the acting user's role.
     *
     * @return actor role
     */
    public Role getActorRole() {
        return actorRole;
    }

    /**
     * Returns the canonical event type.
     *
     * @return event type label
     */
    public String getEventType() {
        return eventType;
    }

    /**
     * Returns the previous status when recording a state transition.
     *
     * @return previous status, or null when not applicable
     */
    public String getFromStatus() {
        return fromStatus;
    }

    /**
     * Returns the target status when recording a state transition.
     *
     * @return new status, or null when not applicable
     */
    public String getToStatus() {
        return toStatus;
    }

    /**
     * Returns optional JSON-encoded event details.
     *
     * @return JSON details string, or null
     */
    public String getDetailsJson() {
        return detailsJson;
    }

    /**
     * Returns the UTC creation timestamp.
     *
     * @return creation instant
     */
    public Instant getCreatedAt() {
        return createdAt;
    }
}
