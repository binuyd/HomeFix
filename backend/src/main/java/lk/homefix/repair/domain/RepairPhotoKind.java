package lk.homefix.repair.domain;

/**
 * Stage at which a photo was attached to a repair request.
 *
 * <p>Customers may only upload {@link #REQUEST} photos when reporting an issue;
 * technicians upload {@link #BEFORE} and {@link #AFTER} evidence photos during work.</p>
 */
public enum RepairPhotoKind {

    /** Initial problem photo uploaded by the customer. */
    REQUEST,

    /** Pre-repair condition photo uploaded by the technician. */
    BEFORE,

    /** Post-repair completion evidence photo uploaded by the technician. */
    AFTER
}
