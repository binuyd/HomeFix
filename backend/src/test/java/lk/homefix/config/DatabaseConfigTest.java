package lk.homefix.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for Neon datasource URL validation, SSL enforcement, pooler detection,
 * and development/test database isolation rules.
 */
class DatabaseConfigTest {

    /**
     * Requires sslmode=require in the JDBC URL.
     */
    @Test
    @DisplayName("SSL requirement accepts sslmode=require and rejects missing SSL")
    void validatesSslModeRequired() {
        assertThatCode(() -> DatabaseConfig.validateSslRequired(
                "jdbc:postgresql://ep-example.ap-southeast-1.aws.neon.tech/homefix?sslmode=require"
        )).doesNotThrowAnyException();

        assertThatThrownBy(() -> DatabaseConfig.validateSslRequired(
                "jdbc:postgresql://ep-example.ap-southeast-1.aws.neon.tech/homefix"
        )).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sslmode=require");
    }

    /**
     * Detects Neon '-pooler' hosts so startup can warn about Flyway direct-connection requirements.
     */
    @Test
    @DisplayName("pooler host detection identifies -pooler endpoints")
    void detectsPoolerHost() {
        assertThat(DatabaseConfig.isPoolerHost(
                "jdbc:postgresql://ep-example-pooler.ap-southeast-1.aws.neon.tech/homefix?sslmode=require"
        )).isTrue();
        assertThat(DatabaseConfig.isPoolerHost(
                "jdbc:postgresql://ep-example.ap-southeast-1.aws.neon.tech/homefix?sslmode=require"
        )).isFalse();
    }

    /**
     * Development database names must not end with _test.
     */
    @Test
    @DisplayName("development database name rejects *_test and accepts normal names")
    void validatesDevelopmentDatabaseName() {
        assertThatCode(() -> DatabaseConfig.validateDevelopmentDatabaseName("homefix"))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> DatabaseConfig.validateDevelopmentDatabaseName("homefix_test"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("_test");
    }

    /**
     * TEST_DB_URL must point to a different database name than DB_URL even on the same Neon host.
     */
    @Test
    @DisplayName("test database URL allows same host with different DB name and rejects same DB name")
    void validatesTestDatabaseAgainstDev() {
        String sameHostDev = "jdbc:postgresql://ep-example.ap-southeast-1.aws.neon.tech/homefix?sslmode=require";
        String sameHostTest = "jdbc:postgresql://ep-example.ap-southeast-1.aws.neon.tech/homefix_test?sslmode=require";
        String sameDbTest = "jdbc:postgresql://ep-example.ap-southeast-1.aws.neon.tech/homefix?sslmode=require";

        assertThatCode(() -> DatabaseConfig.validateTestDatabaseAgainstDev(sameHostTest, sameHostDev))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> DatabaseConfig.validateTestDatabaseAgainstDev(sameDbTest, sameHostDev))
                .isInstanceOf(IllegalStateException.class);
    }
}
