package lk.homefix.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the configured encoder hashes passwords and validates matching input.
 */
class PasswordEncoderConfigTest {

    /**
     * Confirms encoded credentials are not stored verbatim and match the original password.
     */
    @Test
    @DisplayName("BCrypt encodes passwords and verifies matching input")
    void encodesAndMatchesPassword() {
        PasswordEncoder encoder = new PasswordEncoderConfig().passwordEncoder();
        String rawPassword = "correct horse battery staple";

        String encodedPassword = encoder.encode(rawPassword);

        assertThat(encodedPassword).isNotEqualTo(rawPassword);
        assertThat(encoder.matches(rawPassword, encodedPassword)).isTrue();
        assertThat(encoder.matches("wrong password", encodedPassword)).isFalse();
    }
}
