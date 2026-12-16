package lk.homefix.user.domain;

/**
 * Application roles used to enforce HomeFix authorization boundaries.
 *
 * <p>Self-registration is restricted to customer and technician roles in the auth
 * module; administrative accounts must be provisioned separately.</p>
 */
public enum Role {
    /**
     * Customer role for properties, repair requests, approvals and payments.
     */
    CUSTOMER,

    /**
     * Technician role for profiles, quotations, appointments and job work.
     */
    TECHNICIAN,

    /**
     * Administrator role for verification, complaints, disputes and catalog management.
     */
    ADMIN
}
