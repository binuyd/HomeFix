package lk.homefix.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Provides the application's password hashing implementation.
 *
 * <p>BCrypt stores a salted, adaptive hash so raw passwords are never persisted.</p>
 */
@Configuration
public class PasswordEncoderConfig {

    /**
     * Creates the BCrypt encoder used when registering and authenticating accounts.
     *
     * @return configured password encoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
