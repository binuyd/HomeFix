package lk.homefix.common.testing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies the safety guard that prevents test Flyway clean from running on non-test databases.
 */
class TestDatabaseSafetyConfigTest {

    /**
     * Allows database names ending with {@code _test}.
     */
    @Test
    @DisplayName("database names ending with _test are accepted")
    void acceptsTestDatabaseName() {
        assertThatCode(() -> TestDatabaseSafetyConfig.assertTestDatabaseName("homefix_test"))
                .doesNotThrowAnyException();
    }

    /**
     * Rejects development or production database names that do not end with {@code _test}.
     */
    @Test
    @DisplayName("non-test database names are rejected")
    void rejectsNonTestDatabaseName() {
        assertThatThrownBy(() -> TestDatabaseSafetyConfig.assertTestDatabaseName("homefix"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("_test");
        assertThatThrownBy(() -> TestDatabaseSafetyConfig.assertTestDatabaseName(null))
                .isInstanceOf(IllegalStateException.class);
    }
}
