package lk.homefix.auth.repo;

import lk.homefix.auth.domain.RefreshToken;
import lk.homefix.user.domain.Role;
import lk.homefix.user.domain.User;
import lk.homefix.user.repo.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies refresh-token persistence and locking using the configured PostgreSQL database.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RefreshTokenRepositoryTest {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Persists a token digest and retrieves the associated user under a write lock.
     */
    @Test
    @DisplayName("refresh token digest is stored with user relation and can be locked")
    void storesAndLocksRefreshToken() {
        User user = userRepository.saveAndFlush(new User(
                "refresh-token-user@example.test",
                "bcrypt-hash",
                "Refresh Token User",
                null,
                Role.CUSTOMER
        ));
        RefreshToken token = refreshTokenRepository.saveAndFlush(new RefreshToken(
                user,
                "d".repeat(64),
                Instant.now().plusSeconds(3600)
        ));

        assertThat(refreshTokenRepository.findByTokenHashForUpdate(token.getTokenHash()))
                .isPresent()
                .get()
                .satisfies(found -> {
                    assertThat(found.getUser().getEmail()).isEqualTo(user.getEmail());
                    assertThat(found.getRevokedAt()).isNull();
                });
    }
}
