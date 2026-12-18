package lk.homefix.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.net.URI;
import java.util.Arrays;

/**
 * Validates PostgreSQL datasource URLs at startup for Neon compatibility and SSL enforcement.
 *
 * <p>Never logs connection strings, hostnames, usernames, or passwords.</p>
 */
@Configuration
public class DatabaseConfig {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConfig.class);

    /**
     * Validates the configured datasource URL when a {@link DataSource} bean is present.
     *
     * @param environment Spring environment supplying datasource configuration
     * @param dataSourceProvider lazy provider so slice tests without a DataSource are unaffected
     */
    public DatabaseConfig(Environment environment, ObjectProvider<DataSource> dataSourceProvider) {
        if (dataSourceProvider.getIfAvailable() == null) {
            return;
        }
        String jdbcUrl = environment.getProperty("spring.datasource.url", "");
        validateSslRequired(jdbcUrl);
        if (isPoolerHost(jdbcUrl)) {
            log.warn("Datasource host uses '-pooler'. Flyway must use a direct (non-pooled) PostgreSQL connection.");
        }
        boolean isTestProfile = Arrays.asList(environment.getActiveProfiles()).contains("test");
        if (!isTestProfile) {
            // Prevent development/production runs from accidentally targeting a *_test database.
            validateDevelopmentDatabaseName(extractDatabaseName(jdbcUrl));
        }
    }

    /**
     * Ensures the JDBC URL requires TLS ({@code sslmode=require}).
     *
     * @param jdbcUrl configured JDBC URL
     * @throws IllegalStateException if the URL is blank or does not include {@code sslmode=require}
     */
    static void validateSslRequired(String jdbcUrl) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            throw new IllegalStateException("Database URL is required and must include sslmode=require");
        }
        URI uri = parseJdbcUri(jdbcUrl);
        String query = uri.getRawQuery();
        if (query == null) {
            throw new IllegalStateException("Database URL must require SSL (sslmode=require)");
        }
        for (String param : query.split("&")) {
            if ("sslmode=require".equalsIgnoreCase(param)) {
                return;
            }
        }
        throw new IllegalStateException("Database URL must require SSL (sslmode=require)");
    }

    /**
     * Returns {@code true} when the JDBC URL host contains {@code -pooler}.
     *
     * @param jdbcUrl configured JDBC URL
     * @return {@code true} if the host is a Neon pooled endpoint
     */
    static boolean isPoolerHost(String jdbcUrl) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            return false;
        }
        String host = parseJdbcUri(jdbcUrl).getHost();
        return host != null && host.contains("-pooler");
    }

    /**
     * Extracts the PostgreSQL database name from a JDBC URL.
     *
     * @param jdbcUrl configured JDBC URL
     * @return database name without leading slash, or empty string if absent
     */
    static String extractDatabaseName(String jdbcUrl) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            return "";
        }
        String path = parseJdbcUri(jdbcUrl).getPath();
        if (path == null || path.isBlank()) {
            return "";
        }
        return path.startsWith("/") ? path.substring(1) : path;
    }

    /**
     * Ensures the development/production database name does not end with {@code _test}.
     *
     * @param databaseName PostgreSQL database name
     * @throws IllegalStateException if the database name is blank or ends with {@code _test}
     */
    public static void validateDevelopmentDatabaseName(String databaseName) {
        if (databaseName == null || databaseName.isBlank()) {
            throw new IllegalStateException("Development database name must be specified in DB_URL");
        }
        if (databaseName.endsWith("_test")) {
            throw new IllegalStateException(
                    "Development database name must not end with '_test': " + databaseName
            );
        }
    }

    /**
     * Ensures {@code TEST_DB_URL} targets a {@code *_test} database that differs from {@code DB_URL}.
     *
     * <p>Both URLs may share the same Neon host; only the database name must be distinct.</p>
     *
     * @param testDbUrl test datasource JDBC URL
     * @param devDbUrl development datasource JDBC URL, if configured
     * @throws IllegalStateException if the test database name is invalid or matches the dev database
     */
    public static void validateTestDatabaseAgainstDev(String testDbUrl, String devDbUrl) {
        String testDbName = extractDatabaseName(testDbUrl);
        if (testDbName.isBlank() || !testDbName.endsWith("_test")) {
            throw new IllegalStateException(
                    "Test database name must end with '_test': " + testDbName
            );
        }
        if (devDbUrl != null && !devDbUrl.isBlank()) {
            String devDbName = extractDatabaseName(devDbUrl);
            if (testDbName.equalsIgnoreCase(devDbName)) {
                throw new IllegalStateException(
                        "TEST_DB_URL must point to a different database name than DB_URL"
                );
            }
        }
    }

    private static URI parseJdbcUri(String jdbcUrl) {
        String normalized = jdbcUrl.startsWith("jdbc:") ? jdbcUrl.substring("jdbc:".length()) : jdbcUrl;
        return URI.create(normalized);
    }
}
