package lk.homefix.auth.repo;

import jakarta.persistence.LockModeType;
import lk.homefix.auth.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for hashed refresh-token session state.
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    /**
     * Loads a token digest under a write lock so simultaneous rotations cannot both succeed.
     *
     * @param tokenHash SHA-256 digest of the presented raw refresh token
     * @return matching token record if it exists
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from RefreshToken token join fetch token.user where token.tokenHash = :tokenHash")
    Optional<RefreshToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    /**
     * Checks whether a token digest represents an unrevoked, unexpired credential.
     *
     * @param tokenHash SHA-256 digest of the presented raw refresh token
     * @param now current instant
     * @return true only while the matching credential is active
     */
    boolean existsByTokenHashAndRevokedAtIsNullAndExpiresAtAfterAndUserEnabledTrue(String tokenHash, Instant now);
}
