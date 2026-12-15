package lk.homefix.common;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import java.time.Instant;
import java.util.UUID;

/**
 * Shared JPA base for domain entities that require a UUID identifier and UTC timestamps.
 *
 * <p>Keeping lifecycle timestamps here prevents modules from implementing inconsistent audit fields.
 * The database remains responsible for the migration schema and constraints.</p>
 */
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * Sets creation and update timestamps before the entity is first persisted.
     */
    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    /**
     * Updates the modification timestamp before an entity change is persisted.
     */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    /**
     * Returns the entity UUID.
     *
     * @return generated UUID, or null before persistence
     */
    public UUID getId() {
        return id;
    }

    /**
     * Returns when the entity was created.
     *
     * @return UTC creation timestamp
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns when the entity was last updated.
     *
     * @return UTC update timestamp
     */
    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
