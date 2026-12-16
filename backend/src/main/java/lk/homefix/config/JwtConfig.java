package lk.homefix.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Provides the UTC clock used when issuing and validating security tokens.
 */
@Configuration
public class JwtConfig {

    /**
     * Supplies a UTC system clock so token timestamps are independent of host timezone.
     *
     * @return UTC system clock
     */
    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }
}
