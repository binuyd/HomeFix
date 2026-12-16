package lk.homefix.storage.service;

import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.MinioException;
import io.minio.http.Method;
import lk.homefix.config.StorageProperties;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * MinIO-backed storage implementation with generated object keys.
 *
 * <p>Client file names are never accepted as key material. Random UUID object
 * names avoid collisions and prevent a user-controlled name from overwriting
 * another stored object.</p>
 */
@Service
public class MinioStorageService implements StorageService {

    private static final Pattern DIRECTORY_PATTERN = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]{0,63}");
    private static final Duration MAX_URL_EXPIRY = Duration.ofDays(7);

    private final MinioClient minioClient;
    private final StorageProperties storageProperties;
    private final UploadValidator uploadValidator;

    /**
     * Creates the MinIO storage adapter.
     *
     * @param minioClient configured S3-compatible client
     * @param storageProperties bucket configuration
     * @param uploadValidator enforces upload size and media-type limits
     */
    public MinioStorageService(
            MinioClient minioClient,
            StorageProperties storageProperties,
            UploadValidator uploadValidator
    ) {
        this.minioClient = minioClient;
        this.storageProperties = storageProperties;
        this.uploadValidator = uploadValidator;
    }

    /**
     * Uploads content under a validated directory and a random UUID object name.
     *
     * @param directory logical namespace such as repairs or documents
     * @param category intended image or document use
     * @param content readable object bytes
     * @param contentLength exact byte count for the SDK upload
     * @param contentType validated media type
     * @return randomized key to persist in the database
     * @throws IOException if the input stream cannot be read
     * @throws IllegalArgumentException if upload metadata is invalid
     * @throws lk.homefix.common.exception.ValidationException if size or media type is not permitted
     * @throws StorageException if MinIO rejects or cannot complete the upload
     */
    @Override
    public String upload(
            String directory,
            UploadCategory category,
            InputStream content,
            long contentLength,
            String contentType
    ) throws IOException {
        validateDirectory(directory);
        if (content == null) {
            throw new IllegalArgumentException("Upload stream is required");
        }
        uploadValidator.validate(category, contentLength, contentType);

        String storageKey = directory + "/" + UUID.randomUUID();
        PutObjectArgs args = PutObjectArgs.builder()
                .bucket(storageProperties.bucket())
                .object(storageKey)
                .stream(content, contentLength, -1)
                .contentType(contentType)
                .build();
        try {
            minioClient.putObject(args);
            return storageKey;
        } catch (MinioException | InvalidKeyException | NoSuchAlgorithmException exception) {
            throw new StorageException("Could not upload object to storage", exception);
        }
    }

    /**
     * Creates a bounded, short-lived signed URL for a stored object.
     *
     * @param storageKey generated storage key
     * @param expiry requested lifetime, no longer than seven days
     * @return signed object URL
     * @throws IllegalArgumentException if key or expiry is invalid
     * @throws StorageException if MinIO cannot create the signed URL
     */
    @Override
    public URI getUrl(String storageKey, Duration expiry) {
        validateStorageKey(storageKey);
        int expirySeconds = validateExpiry(expiry);
        try {
            String url = minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(storageProperties.bucket())
                            .object(storageKey)
                            .expiry(expirySeconds)
                            .build()
            );
            return new URI(url);
        } catch (MinioException | InvalidKeyException | NoSuchAlgorithmException | IOException
                 | URISyntaxException exception) {
            throw new StorageException("Could not generate a signed storage URL", exception);
        }
    }

    /**
     * Deletes the object identified by a generated storage key.
     *
     * @param storageKey generated storage key
     * @throws IllegalArgumentException if the key is not a valid generated key
     * @throws StorageException if MinIO cannot delete the object
     */
    @Override
    public void delete(String storageKey) {
        validateStorageKey(storageKey);
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(storageProperties.bucket())
                            .object(storageKey)
                            .build()
            );
        } catch (MinioException | InvalidKeyException | NoSuchAlgorithmException | IOException exception) {
            throw new StorageException("Could not delete object from storage", exception);
        }
    }

    private void validateDirectory(String directory) {
        if (directory == null || !DIRECTORY_PATTERN.matcher(directory).matches()) {
            throw new IllegalArgumentException("Storage directory must be a single safe path segment");
        }
    }

    private void validateStorageKey(String storageKey) {
        if (storageKey == null) {
            throw new IllegalArgumentException("Storage key is required");
        }
        String[] parts = storageKey.split("/", -1);
        if (parts.length != 2 || !DIRECTORY_PATTERN.matcher(parts[0]).matches()) {
            throw new IllegalArgumentException("Storage key is invalid");
        }
        try {
            if (!UUID.fromString(parts[1]).toString().equals(parts[1])) {
                throw new IllegalArgumentException("Storage key is invalid");
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Storage key is invalid", exception);
        }
    }

    private int validateExpiry(Duration expiry) {
        if (expiry == null
                || expiry.isZero()
                || expiry.isNegative()
                || expiry.compareTo(MAX_URL_EXPIRY) > 0
                || expiry.getNano() != 0) {
            throw new IllegalArgumentException("URL expiry must be whole seconds between 1 second and 7 days");
        }
        return Math.toIntExact(expiry.getSeconds());
    }
}
