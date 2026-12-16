package lk.homefix.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies method-level authorization grants each sample operation only to its role.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(MethodSecurityConfigTest.SecuredOperationsConfiguration.class)
class MethodSecurityConfigTest {

    @Autowired
    private SecuredOperations securedOperations;

    /**
     * Clears the thread-local authentication after each method-security scenario.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Allows a customer to invoke customer operations and rejects a technician.
     */
    @Test
    @DisplayName("customer-only operation accepts CUSTOMER and rejects TECHNICIAN")
    void customerOperationRequiresCustomerRole() {
        authenticateAs("CUSTOMER");
        assertThat(securedOperations.customerOnly()).isEqualTo("customer");

        authenticateAs("TECHNICIAN");
        assertThatThrownBy(securedOperations::customerOnly)
                .isInstanceOf(AccessDeniedException.class);
    }

    /**
     * Allows a technician to invoke technician operations and rejects a customer.
     */
    @Test
    @DisplayName("technician-only operation accepts TECHNICIAN and rejects CUSTOMER")
    void technicianOperationRequiresTechnicianRole() {
        authenticateAs("TECHNICIAN");
        assertThat(securedOperations.technicianOnly()).isEqualTo("technician");

        authenticateAs("CUSTOMER");
        assertThatThrownBy(securedOperations::technicianOnly)
                .isInstanceOf(AccessDeniedException.class);
    }

    /**
     * Allows an administrator to invoke admin operations and rejects a customer.
     */
    @Test
    @DisplayName("admin-only operation accepts ADMIN and rejects CUSTOMER")
    void adminOperationRequiresAdminRole() {
        authenticateAs("ADMIN");
        assertThat(securedOperations.adminOnly()).isEqualTo("admin");

        authenticateAs("CUSTOMER");
        assertThatThrownBy(securedOperations::adminOnly)
                .isInstanceOf(AccessDeniedException.class);
    }

    private void authenticateAs(String role) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        "test-user",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role))
                )
        );
    }

    /**
     * Supplies a small secured bean so tests exercise Spring's real method interceptor.
     */
    @TestConfiguration
    static class SecuredOperationsConfiguration {

        /**
         * Creates sample operations protected by each application role.
         *
         * @return methods whose access is controlled by {@code @PreAuthorize}
         */
        @Bean
        SecuredOperations securedOperations() {
            return new SecuredOperations();
        }
    }

    /**
     * Test-only sample operations representing customer, technician and admin boundaries.
     */
    static class SecuredOperations {

        /**
         * Returns a marker when the caller has the customer role.
         *
         * @return customer access marker
         */
        @PreAuthorize("hasRole('CUSTOMER')")
        public String customerOnly() {
            return "customer";
        }

        /**
         * Returns a marker when the caller has the technician role.
         *
         * @return technician access marker
         */
        @PreAuthorize("hasRole('TECHNICIAN')")
        public String technicianOnly() {
            return "technician";
        }

        /**
         * Returns a marker when the caller has the administrator role.
         *
         * @return administrator access marker
         */
        @PreAuthorize("hasRole('ADMIN')")
        public String adminOnly() {
            return "admin";
        }
    }
}
