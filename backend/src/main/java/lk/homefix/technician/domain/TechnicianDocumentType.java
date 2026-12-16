package lk.homefix.technician.domain;

/**
 * Accepted administrator-verification document categories for technician onboarding.
 */
public enum TechnicianDocumentType {
    /** National identity document used to confirm the technician's identity. */
    NIC,

    /** Professional or trade qualification certificate. */
    CERTIFICATE,

    /** Evidence of prior repair work when a formal certificate is unavailable. */
    WORK_PROOF
}
