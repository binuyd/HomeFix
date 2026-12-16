package lk.homefix.common.exception;

/**
 * Signals an invalid state transition or conflicting operation.
 */
public class ConflictException extends RuntimeException {
    /**
     * Creates a conflict exception.
     *
     * @param message human-readable conflict description
     */
    public ConflictException(String message) {
        super(message);
    }
}
