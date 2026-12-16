package lk.homefix.common.exception;

/**
 * Signals that authentication credentials are missing or invalid.
 */
public class UnauthorizedException extends RuntimeException {

    /**
     * Creates an authentication failure.
     *
     * @param message safe authentication error message
     */
    public UnauthorizedException(String message) {
        super(message);
    }
}
