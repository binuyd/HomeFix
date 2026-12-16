package lk.homefix.common.exception;

/**
 * Signals that a requested resource or aggregate does not exist.
 */
public class NotFoundException extends RuntimeException {
    /**
     * Creates a not-found exception.
     *
     * @param message human-readable resource description
     */
    public NotFoundException(String message) {
        super(message);
    }
}
