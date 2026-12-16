package lk.homefix.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Enables method-level authorization for service and controller boundaries.
 */
@Configuration
@EnableMethodSecurity
public class MethodSecurityConfig {
}
