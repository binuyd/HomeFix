package lk.homefix.auth.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lk.homefix.common.BaseEntity;
import lk.homefix.user.domain.User;

import java.time.Instant;

/**
 * Persisted refresh-session state for one user.
 *
 * <p>Only the SHA-256 digest of the opaque token is stored, so a database read
 * cannot be used directly as a bearer credential.</p>
 */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64, updatable = false)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    /**
     * Creates an empty refresh token for JPA.
     */
    protected RefreshToken() {
    }

    /**
     * Creates an active refresh-token record from a digest.
     *
     * @param user account that owns this refresh session
     * @param tokenHash SHA-256 digest of the raw token
     * @param expiresAt expiry instant
     */
    public RefreshToken(User user, String tokenHash, Instant expiresAt) {
        this.user = user;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    /**
     * Returns the account associated with this refresh session.
     *
     * @return token owner
     */
    public User getUser() {
        return user;
    }

    /**
     * Returns the stored token digest.
     *
     * @return lowercase hexadecimal SHA-256 digest
     */
    public String getTokenHash() {
        return tokenHash;
    }

    /**
     * Returns when this refresh credential expires.
     *
     * @return expiry instant
     */
    public Instant getExpiresAt() {
        return expiresAt;
    }

    /**
     * Returns when the credential was revoked.
     *
     * @return revocation instant, or null while active
     */
    public Instant getRevokedAt() {
        return revokedAt;
    }

    /**
     * Marks this refresh credential unusable.
     *
     * @param revokedAt instant at which the credential is revoked
     */
    public void revoke(Instant revokedAt) {
        if (this.revokedAt == null) {
            this.revokedAt = revokedAt;
        }
    }

    /**
     * Reports whether this credential is active at the supplied instant.
     *
     * @param instant current time
     * @return true when not revoked and not expired
     */
    public boolean isActiveAt(Instant instant) {
        return revokedAt == null && expiresAt.isAfter(instant);
    }
}
