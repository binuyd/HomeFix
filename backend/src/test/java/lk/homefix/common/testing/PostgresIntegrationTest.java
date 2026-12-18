package lk.homefix.common.testing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JUnit base contract for integration tests that require a real local PostgreSQL database.
 *
 * <p>Uses the {@code test} Spring profile configured in {@code application-test.yml}
 * (defaulting to {@code homefix_test}) and verifies the database name ends with {@code _test}.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class PostgresIntegrationTest {

    /**
     * Verifies Flyway and the local PostgreSQL test database are usable and end with {@code _test}.
     */
    @Test
    @DisplayName("PostgreSQL local test database answers a live SQL query")
    void postgresConnectionWorks(@Autowired JdbcTemplate jdbcTemplate) {
        String dbName = jdbcTemplate.queryForObject("SELECT current_database()", String.class);
        Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        assertThat(dbName).endsWith("_test");
        assertThat(result).isEqualTo(1);
    }
}
