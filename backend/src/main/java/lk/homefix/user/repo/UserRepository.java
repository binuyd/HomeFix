package lk.homefix.user.repo;

import lk.homefix.user.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data repository for persisted HomeFix user accounts.
 *
 * <p>Only identity lookup operations belong here; authentication and role
 * authorization remain in auth and security services.</p>
 */
public interface UserRepository extends JpaRepository<User, UUID> {

    /**
     * Finds a user account by its unique normalized email address.
     *
     * @param email normalized email address
     * @return matching account if present
     */
    Optional<User> findByEmail(String email);

    /**
     * Checks whether an email address is already registered.
     *
     * @param email normalized email address
     * @return true when the email is in use
     */
    boolean existsByEmail(String email);
}
