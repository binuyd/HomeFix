package lk.homefix.common.testing;

import lk.homefix.config.DatabaseConfig;
import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Guards test-profile Flyway execution so {@code flyway.clean()} can only ever run
 * against a PostgreSQL database whose name ends with {@code _test} and differs from {@code DB_URL}.
 */
@Configuration
@Profile("test")
public class TestDatabaseSafetyConfig {

    /**
     * Verifies the target database name ends with {@code _test} and differs from {@code DB_URL}
     * before cleaning and migrating.
     *
     * @param environment Spring environment used to compare {@code TEST_DB_URL} and {@code DB_URL}
     * @return Flyway strategy that refuses non-test or shared databases
     */
    @Bean
    public FlywayMigrationStrategy testFlywayMigrationStrategy(Environment environment) {
        return flyway -> {
            assertTestDatabase(flyway.getConfiguration().getDataSource());
            String testUrl = environment.getProperty("spring.datasource.url", "");
            String devUrl = environment.getProperty("DB_URL", "");
            DatabaseConfig.validateTestDatabaseAgainstDev(testUrl, devUrl);
            flyway.clean();
            flyway.migrate();
        };
    }

    /**
     * Inspects the active JDBC catalog name and aborts if it does not end with {@code _test}.
     *
     * @param dataSource configured test datasource
     */
    static void assertTestDatabase(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            String databaseName = connection.getCatalog();
            assertTestDatabaseName(databaseName);
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not verify test database name", exception);
        }
    }

    /**
     * Validates that a database name ends with {@code _test}.
     *
     * @param databaseName PostgreSQL database name
     */
    static void assertTestDatabaseName(String databaseName) {
        if (databaseName == null || !databaseName.endsWith("_test")) {
            throw new IllegalStateException(
                    "Refusing to run test suite against non-test database: " + databaseName
                            + ". Test database name must end with '_test'."
            );
        }
    }
}
