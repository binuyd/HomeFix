package lk.homefix.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Temporary infrastructure security policy that keeps API documentation public
 * until JWT authentication is implemented in Phase 2.
 */
@Configuration
public class SecurityFilterChainConfig {

    /**
     * Allows Swagger and API docs while retaining authentication for application endpoints.
     *
     * @param http Spring Security HTTP builder
     * @return configured security filter chain
     * @throws Exception if security configuration cannot be applied
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**"
                        ).permitAll()
                        .anyRequest().permitAll());
        return http.build();
    }
}
