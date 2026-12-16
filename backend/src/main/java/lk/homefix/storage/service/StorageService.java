package lk.homefix.storage.service;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.Duration;

/**
 * Storage operations used by photos, verification documents and generated reports.
 *
 * <p>Callers persist only the returned storage key. The implementation owns key
 * generation and provider-specific credentials, preventing file names or paths
 * supplied by clients from controlling object-storage layout.</p>
 */
public interface StorageService {

    /**
     * Uploads content and returns the provider-independent storage key.
     *
     * @param directory logical namespace such as repairs, documents or passports
     * @param category intended image or document use
     * @param content readable object bytes
     * @param contentLength exact byte count for the SDK upload
     * @param contentType validated media type
     * @return randomized storage key to persist in the database
     * @throws IOException if the upload stream cannot be read
     * @throws lk.homefix.common.exception.ValidationException if size or media type is not permitted
     */
    String upload(
            String directory,
            UploadCategory category,
            InputStream content,
            long contentLength,
            String contentType
    ) throws IOException;

    /**
     * Creates a short-lived URL for reading a stored object.
     *
     * @param storageKey provider-independent key returned by {@link #upload}
     * @param expiry maximum lifetime of the generated URL
     * @return signed object URL
     */
    URI getUrl(String storageKey, Duration expiry);

    /**
     * Deletes a stored object.
     *
     * @param storageKey provider-independent key returned by {@link #upload}
     */
    void delete(String storageKey);
}
