package lk.homefix.technician.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lk.homefix.common.BaseEntity;
import java.util.UUID;

/**
 * Join record linking a technician profile to one offered service category.
 *
 * <p>The category is represented by its UUID so the technician module does not
 * depend on the catalog module's JPA entity. A profile can have many records,
 * while the database prevents duplicate category assignments.</p>
 */
@Entity
@Table(
        name = "technician_category",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_technician_category_pair",
                columnNames = {"technician_id", "category_id"}
        )
)
public class TechnicianCategory extends BaseEntity {

    @Column(name = "technician_id", nullable = false, updatable = false)
    private UUID technicianId;

    @Column(name = "category_id", nullable = false, updatable = false)
    private UUID categoryId;

    /**
     * Creates an empty join record for JPA.
     */
    protected TechnicianCategory() {
    }

    /**
     * Links a technician profile to a service category.
     *
     * @param technicianId UUID of the technician profile
     * @param categoryId UUID of the service category
     */
    public TechnicianCategory(UUID technicianId, UUID categoryId) {
        this.technicianId = technicianId;
        this.categoryId = categoryId;
    }

    /**
     * Returns the linked technician profile UUID.
     *
     * @return technician profile UUID
     */
    public UUID getTechnicianId() {
        return technicianId;
    }

    /**
     * Returns the linked service category UUID.
     *
     * @return service category UUID
     */
    public UUID getCategoryId() {
        return categoryId;
    }
}
