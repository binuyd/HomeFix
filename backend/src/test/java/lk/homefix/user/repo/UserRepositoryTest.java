package lk.homefix.user.repo;

import lk.homefix.user.domain.Role;
import lk.homefix.user.domain.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies persistence mapping and lookup operations for user accounts.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * Verifies a user can be persisted and found by normalized email.
     */
    @Test
    @DisplayName("save and lookup a user by email")
    void savesAndFindsUserByEmail() {
        User user = new User(
                "repository.user@example.test",
                "$2a$10$repository-user-test-hash",
                "Repository User",
                "+94770000000",
                Role.CUSTOMER
        );

        userRepository.saveAndFlush(user);

        assertThat(userRepository.findByEmail("repository.user@example.test"))
                .isPresent()
                .get()
                .extracting(User::getFullName, User::getRole, User::isEnabled)
                .containsExactly("Repository User", Role.CUSTOMER, true);
        assertThat(userRepository.existsByEmail("repository.user@example.test")).isTrue();
    }

    /**
     * Verifies unknown emails do not match and the existence query returns false.
     */
    @Test
    @DisplayName("unknown email lookup returns empty")
    void unknownEmailReturnsEmpty() {
        assertThat(userRepository.findByEmail("missing@example.test")).isEmpty();
        assertThat(userRepository.existsByEmail("missing@example.test")).isFalse();
    }

    /**
     * Verifies Flyway seeds the documented development administrator account.
     */
    @Test
    @DisplayName("development admin account is seeded by migration")
    void findsSeededDevelopmentAdmin() {
        User seededAdmin = userRepository.findByEmail("admin@homefix.local").orElseThrow();

        assertThat(seededAdmin.getFullName()).isEqualTo("HomeFix Development Admin");
        assertThat(seededAdmin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(seededAdmin.isEnabled()).isTrue();
        assertThat(passwordEncoder.matches("password", seededAdmin.getPasswordHash())).isTrue();
    }
}
