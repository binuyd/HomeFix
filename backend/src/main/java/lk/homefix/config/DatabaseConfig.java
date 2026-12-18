package lk.homefix.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.net.URI;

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

    private static URI parseJdbcUri(String jdbcUrl) {
        String normalized = jdbcUrl.startsWith("jdbc:") ? jdbcUrl.substring("jdbc:".length()) : jdbcUrl;
        return URI.create(normalized);
    }
}
