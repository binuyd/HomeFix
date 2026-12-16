package lk.homefix.common.exception;

/**
 * Signals a service-level validation failure that is not handled by Bean Validation.
 */
public class ValidationException extends RuntimeException {
    /**
     * Creates a validation exception.
     *
     * @param message human-readable validation description
     */
    public ValidationException(String message) {
        super(message);
    }
}
