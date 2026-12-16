package lk.homefix.storage.service;

/**
 * Signals a failed operation against the configured object-storage provider.
 */
public class StorageException extends RuntimeException {

    /**
     * Creates a storage failure with its underlying provider exception.
     *
     * @param message safe operation-level explanation
     * @param cause provider exception
     */
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
