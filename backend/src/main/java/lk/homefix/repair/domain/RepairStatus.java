package lk.homefix.repair.domain;

/**
 * Lifecycle states for a customer repair request in the repair module.
 *
 * <p>Default happy-path flow:
 * {@code SUBMITTED -> QUOTED -> QUOTE_APPROVED -> SCHEDULED -> IN_PROGRESS
 * -> COMPLETED_BY_TECH -> PAYMENT_PENDING -> CLOSED}.
 * Requests may also end in {@link #CANCELLED} or {@link #DECLINED}.</p>
 */
public enum RepairStatus {

    /** Request has been created by the customer and is awaiting a technician quotation or decline. */
    SUBMITTED,

    /** Technician has submitted an itemized quotation awaiting customer approval or rejection. */
    QUOTED,

    /** Customer has approved a quotation; quotation is locked and an appointment can be scheduled. */
    QUOTE_APPROVED,

    /** An appointment slot is confirmed and the technician is scheduled to arrive. */
    SCHEDULED,

    /** Technician has verified the arrival code on site and work is underway. */
    IN_PROGRESS,

    /** Technician has uploaded before/after photos, set final cost/warranty, and marked work done. */
    COMPLETED_BY_TECH,

    /** Customer confirmed completion and cash settlement is awaiting dual confirmation. */
    PAYMENT_PENDING,

    /** Payment is confirmed (or zero-cost warranty work is confirmed); record is terminal and immutable. */
    CLOSED,

    /** Customer cancelled the request before work started (reason required). */
    CANCELLED,

    /** Target technician declined the submitted request. */
    DECLINED;

    /**
     * Checks whether this status may transition to {@code next} according to {@code AGENTS.md} §5.1.
     *
     * <p>Terminal states ({@link #CLOSED}, {@link #CANCELLED}, {@link #DECLINED}) never transition
     * further; issues after closing are handled by creating a linked warranty claim.</p>
     *
     * @param next target lifecycle status
     * @return {@code true} only when the transition is permitted by the repair state machine
     */
    public boolean canTransitionTo(RepairStatus next) {
        if (next == null) {
            return false;
        }

        return switch (this) {
            case SUBMITTED -> switch (next) {
                // Technician submits an itemized quotation -> customer is notified to review.
                case QUOTED -> true;
                // Technician declines the request -> customer is notified to pick another technician.
                case DECLINED -> true;
                // Customer cancels before work starts (guard: non-blank reason) -> technician notified.
                case CANCELLED -> true;
                default -> false;
            };
            case QUOTED -> switch (next) {
                // Customer approves the quotation -> quotation is locked; appointment scheduling opens.
                case QUOTE_APPROVED -> true;
                // Customer rejects the quotation (guard: note) -> technician may submit a revised version.
                case SUBMITTED -> true;
                // Customer cancels before work starts (guard: non-blank reason) -> technician notified.
                case CANCELLED -> true;
                default -> false;
            };
            case QUOTE_APPROVED -> switch (next) {
                // Appointment confirmed (guard: within availability, no overlap) -> arrival code active.
                case SCHEDULED -> true;
                // Customer cancels before arrival (guard: non-blank reason) -> frees slot, notifies tech.
                case CANCELLED -> true;
                default -> false;
            };
            case SCHEDULED -> switch (next) {
                // Technician enters valid ARRIVAL code (guard: code valid & not locked) -> proves presence.
                case IN_PROGRESS -> true;
                // Customer cancels before arrival (guard: non-blank reason) -> frees slot, notifies tech.
                case CANCELLED -> true;
                default -> false;
            };
            case IN_PROGRESS -> switch (next) {
                // Technician marks complete (guards: >=1 BEFORE & >=1 AFTER photo, finalCost == expectedTotal,
                // warrantyDays set, no PROPOSED change order pending) -> customer notified to confirm.
                case COMPLETED_BY_TECH -> true;
                default -> false;
            };
            case COMPLETED_BY_TECH -> switch (next) {
                // Customer confirms work or technician enters COMPLETION code -> PaymentRecord created.
                case PAYMENT_PENDING -> true;
                // Customer disputes work / reopens (guard: reason required) -> technician notified.
                case IN_PROGRESS -> true;
                // Zero-cost completion only (guard: finalCost == 0, e.g. warranty claim) -> skips payment,
                // publishes JobCompletedEvent.
                case CLOSED -> true;
                default -> false;
            };
            case PAYMENT_PENDING -> switch (next) {
                // PaymentRecord reaches CONFIRMED (customer or admin resolution) -> generates PDF receipt
                // and publishes JobCompletedEvent.
                case CLOSED -> true;
                default -> false;
            };
            // Terminal states: CLOSED, CANCELLED, and DECLINED cannot transition further.
            // Post-closure issues within the warranty window create a new linked warranty-claim request.
            case CLOSED, CANCELLED, DECLINED -> false;
        };
    }
}
