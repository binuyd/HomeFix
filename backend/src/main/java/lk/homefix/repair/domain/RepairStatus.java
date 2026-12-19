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
    DECLINED
}
