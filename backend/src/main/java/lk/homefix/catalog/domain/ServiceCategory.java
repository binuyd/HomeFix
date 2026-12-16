package lk.homefix.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.homefix.common.BaseEntity;

/**
 * Admin-managed category used to classify HomeFix repair requests.
 *
 * <p>An inactive category remains in history but must not appear in new
 * customer or technician selections.</p>
 */
@Entity
@Table(name = "service_category")
public class ServiceCategory extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    /**
     * Creates an empty category for JPA.
     */
    protected ServiceCategory() {
    }

    /**
     * Creates an active service category.
     *
     * @param name unique human-readable category name
     */
    public ServiceCategory(String name) {
        this.name = name;
        this.active = true;
    }

    /**
     * Returns the category display name.
     *
     * @return unique human-readable name
     */
    public String getName() {
        return name;
    }

    /**
     * Updates the category display name.
     *
     * @param name unique human-readable name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Reports whether the category may be selected for new work.
     *
     * @return true if active
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Enables or disables selection of this category.
     *
     * @param active whether the category is available
     */
    public void setActive(boolean active) {
        this.active = active;
    }
}
