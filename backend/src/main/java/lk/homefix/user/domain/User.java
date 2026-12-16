package lk.homefix.user.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lk.homefix.common.BaseEntity;

/**
 * Registered HomeFix account with authentication credentials and an application role.
 *
 * <p>Passwords are stored only as BCrypt hashes; the entity never holds plaintext
 * credentials or exposes a password field through API DTOs.</p>
 */
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;

    @Column(name = "phone", length = 32)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 32)
    private Role role;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    /**
     * Creates an empty user for JPA.
     */
    protected User() {
    }

    /**
     * Creates a new registered user.
     *
     * @param email normalized account email
     * @param passwordHash BCrypt password hash
     * @param fullName account display name
     * @param phone optional Sri Lankan or international phone number
     * @param role application authorization role
     */
    public User(String email, String passwordHash, String fullName, String phone, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.phone = phone;
        this.role = role;
        this.enabled = true;
    }

    /**
     * Returns the account email.
     *
     * @return normalized email address
     */
    public String getEmail() {
        return email;
    }

    /**
     * Updates the account email.
     *
     * @param email normalized email address
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * Returns the stored BCrypt password hash.
     *
     * @return BCrypt hash
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Updates the stored password hash.
     *
     * @param passwordHash BCrypt hash
     */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /**
     * Returns the user's full name.
     *
     * @return account display name
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * Updates the user's full name.
     *
     * @param fullName account display name
     */
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    /**
     * Returns the optional phone number.
     *
     * @return phone number or null
     */
    public String getPhone() {
        return phone;
    }

    /**
     * Updates the optional phone number.
     *
     * @param phone phone number or null
     */
    public void setPhone(String phone) {
        this.phone = phone;
    }

    /**
     * Returns the application role.
     *
     * @return customer, technician or administrator role
     */
    public Role getRole() {
        return role;
    }

    /**
     * Updates the application role.
     *
     * @param role application role
     */
    public void setRole(Role role) {
        this.role = role;
    }

    /**
     * Reports whether authentication is enabled for this account.
     *
     * @return true when the account may authenticate
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Enables or disables authentication for this account.
     *
     * @param enabled authentication availability
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
