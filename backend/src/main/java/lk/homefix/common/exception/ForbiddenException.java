package lk.homefix.common.exception;

/**
 * Signals that an authenticated user is not permitted to perform an operation.
 */
public class ForbiddenException extends RuntimeException {
    /**
     * Creates a forbidden exception.
     *
     * @param message human-readable authorization description
     */
    public ForbiddenException(String message) {
        super(message);
    }
}
