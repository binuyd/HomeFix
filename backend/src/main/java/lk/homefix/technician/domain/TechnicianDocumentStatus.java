package lk.homefix.technician.domain;

/**
 * Administrator review result for one private technician verification document.
 */
public enum TechnicianDocumentStatus {
    /** Document is waiting for administrator review. */
    PENDING,

    /** Administrator accepted the document as valid verification evidence. */
    APPROVED,

    /** Administrator rejected the document as insufficient or invalid evidence. */
    REJECTED
}
