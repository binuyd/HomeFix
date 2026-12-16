package lk.homefix.technician.domain;

/**
 * Review state for a technician profile in the technician onboarding module.
 *
 * <p>Only {@link #APPROVED} technicians may appear in customer search results.
 * Transition rules are enforced by the technician state machine.</p>
 */
public enum VerificationStatus {
    /** Profile is awaiting an administrator's review and is not searchable. */
    PENDING,

    /** Profile passed administrator review and may be shown in technician search. */
    APPROVED,

    /** Profile failed review and remains hidden until the technician addresses the rejection. */
    REJECTED,

    /** Previously approved profile is temporarily blocked from new customer searches. */
    SUSPENDED
}
