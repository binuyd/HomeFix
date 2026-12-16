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
    SUSPENDED;

    /**
     * Reports whether an administrator may move this profile to another state.
     *
     * <p>Rejected profiles are terminal in the current onboarding flow. A new
     * application process would be needed before they could be reviewed again.</p>
     *
     * @param next requested verification state
     * @return true only for a transition defined by the technician verification workflow
     */
    public boolean canTransitionTo(VerificationStatus next) {
        if (next == null) {
            return false;
        }

        return switch (this) {
            // An administrator approves a pending application after reviewing its documents.
            case PENDING -> next == APPROVED || next == REJECTED;
            // An administrator may suspend an approved technician from new customer searches.
            case APPROVED -> next == SUSPENDED;
            // Rejected profiles are terminal until a separate reapplication workflow exists.
            case REJECTED -> false;
            // An administrator may restore a suspended technician after review.
            case SUSPENDED -> next == APPROVED;
        };
    }
}
