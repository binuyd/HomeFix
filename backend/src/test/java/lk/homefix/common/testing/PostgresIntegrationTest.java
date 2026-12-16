package lk.homefix.common.testing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JUnit base contract for integration tests that require the real PostgreSQL engine.
 *
 * <p>Each test class shares the static container within its JVM and supplies the
 * generated JDBC URL, username and password to Spring dynamically.</p>
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
public abstract class PostgresIntegrationTest {

    @Container
    protected static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    /**
     * Registers container connection values before the Spring application context starts.
     *
     * @param registry dynamic Spring property registry
     */
    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        registry.add("homefix.jwt.secret", () -> "test-only-homefix-jwt-secret-with-at-least-32-bytes");
    }

    /**
     * Verifies Flyway and PostgreSQL are usable by a derived integration test.
     */
    @Test
    @DisplayName("PostgreSQL integration container answers a live SQL query")
    void postgresConnectionWorks(@Autowired JdbcTemplate jdbcTemplate) {
        Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        assertThat(result).isEqualTo(1);
    }
}
