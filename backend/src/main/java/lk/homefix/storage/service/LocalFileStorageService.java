package lk.homefix.storage.service;

import lk.homefix.common.exception.ForbiddenException;
import lk.homefix.common.exception.NotFoundException;
import lk.homefix.common.exception.ValidationException;
import lk.homefix.config.StorageProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Local-filesystem storage implementation with randomized keys and HMAC-signed download URLs.
 *
 * <p>Client file names are never accepted as key material. All resolved paths are normalized
 * and verified to stay inside the configured base directory to prevent path traversal.</p>
 */
@Service
public class LocalFileStorageService implements StorageService {

    private static final Pattern DIRECTORY_PATTERN = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]{0,63}");
    private static final Duration MAX_URL_EXPIRY = Duration.ofDays(7);
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Map<String, String> EXTENSION_BY_TYPE = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "application/pdf", ".pdf"
    );
    private static final Map<String, MediaType> MEDIA_TYPE_BY_EXTENSION = Map.of(
            ".jpg", MediaType.IMAGE_JPEG,
            ".png", MediaType.IMAGE_PNG,
            ".webp", MediaType.parseMediaType("image/webp"),
            ".pdf", MediaType.APPLICATION_PDF
    );

    private final Path baseDir;
    private final byte[] signingSecret;
    private final UploadValidator uploadValidator;
    private final Clock clock;

    /**
     * Creates the local storage service using system UTC time.
     *
     * @param storageProperties configured base directory and HMAC signing secret
     * @param uploadValidator enforces upload size and media-type limits
     */
    @Autowired
    public LocalFileStorageService(
            StorageProperties storageProperties,
            UploadValidator uploadValidator
    ) {
        this(storageProperties, uploadValidator, Clock.systemUTC());
    }

    /**
     * Creates the local storage service with an explicit clock for deterministic expiry testing.
     *
     * @param storageProperties configured base directory and HMAC signing secret
     * @param uploadValidator enforces upload size and media-type limits
     * @param clock time source used for URL expiration checks
     */
    public LocalFileStorageService(
            StorageProperties storageProperties,
            UploadValidator uploadValidator,
            Clock clock
    ) {
        this.baseDir = Path.of(storageProperties.dir()).toAbsolutePath().normalize();
        this.signingSecret = storageProperties.fileSecret().getBytes(StandardCharsets.UTF_8);
        this.uploadValidator = uploadValidator;
        this.clock = clock;
        try {
            Files.createDirectories(this.baseDir);
        } catch (IOException exception) {
            throw new StorageException("Could not initialize local storage directory", exception);
        }
    }

    /**
     * Uploads content under a validated directory and a random UUID file name.
     *
     * @param directory logical namespace such as repairs or documents
     * @param category intended image or document use
     * @param content readable object bytes
     * @param contentLength exact byte count of the uploaded file
     * @param contentType validated media type
     * @return randomized storage key to persist in the database
     * @throws IOException if the input stream cannot be read or written
     * @throws IllegalArgumentException if upload metadata is invalid
     * @throws ValidationException if size or media type is not permitted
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

        String extension = EXTENSION_BY_TYPE.getOrDefault(
                contentType == null ? "" : contentType.trim().toLowerCase(),
                ""
        );
        String storageKey = directory + "/" + UUID.randomUUID() + extension;
        Path target = resolveSafePath(storageKey);

        Files.createDirectories(target.getParent());
        Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        return storageKey;
    }

    /**
     * Creates a short-lived HMAC-signed backend URL for reading a stored file.
     *
     * @param storageKey generated storage key
     * @param expiry requested lifetime, no longer than seven days
     * @return signed relative backend URL
     * @throws IllegalArgumentException if expiry is invalid
     * @throws ValidationException if storageKey fails path-traversal checks
     */
    @Override
    public URI getUrl(String storageKey, Duration expiry) {
        resolveSafePath(storageKey);
        long expirySeconds = validateExpiry(expiry);
        long expiresAt = clock.instant().plusSeconds(expirySeconds).getEpochSecond();
        String signature = computeSignature(storageKey, expiresAt);
        return URI.create("/api/v1/files/" + storageKey + "?expires=" + expiresAt + "&sig=" + signature);
    }

    /**
     * Deletes the file identified by a storage key if it exists.
     *
     * @param storageKey generated storage key
     * @throws ValidationException if storageKey fails path-traversal checks
     * @throws StorageException if the file cannot be deleted
     */
    @Override
    public void delete(String storageKey) {
        Path target = resolveSafePath(storageKey);
        try {
            Files.deleteIfExists(target);
        } catch (IOException exception) {
            throw new StorageException("Could not delete file from storage", exception);
        }
    }

    /**
     * Verifies a signed download request and returns the file resource and media type.
     *
     * @param storageKey relative storage key extracted from the request path
     * @param expiresAt epoch seconds expiration timestamp from the query string
     * @param signature HMAC-SHA256 signature from the query string
     * @return readable file resource and resolved media type
     * @throws ValidationException if the storage key attempts path traversal
     * @throws ForbiddenException if the link is expired or the signature does not match
     * @throws NotFoundException if the file does not exist on disk
     */
    public StoredFile openForRead(String storageKey, long expiresAt, String signature) {
        Path target = resolveSafePath(storageKey);
        if (signature == null || signature.isBlank()) {
            throw new ForbiddenException("File signature is required");
        }
        // Check expiry before signature verification? Either order is fine; constant-time compare protects the secret.
        if (clock.instant().getEpochSecond() > expiresAt) {
            throw new ForbiddenException("Signed file link has expired");
        }
        String expectedSignature = computeSignature(storageKey, expiresAt);
        // Constant-time comparison prevents timing side-channel attacks against the HMAC signature.
        boolean valid = MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
        if (!valid) {
            throw new ForbiddenException("Invalid file signature");
        }
        if (!Files.isRegularFile(target)) {
            throw new NotFoundException("File was not found");
        }
        return new StoredFile(new FileSystemResource(target), resolveMediaType(storageKey));
    }

    /**
     * Normalizes {@code storageKey} under {@code baseDir} and rejects any traversal outside it.
     */
    Path resolveSafePath(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new ValidationException("Storage key is required");
        }
        if (storageKey.contains("\\") || storageKey.startsWith("/") || storageKey.contains("..")) {
            throw new ValidationException("Invalid storage path");
        }
        Path resolved = baseDir.resolve(storageKey).normalize();
        if (!resolved.startsWith(baseDir) || resolved.equals(baseDir)) {
            throw new ValidationException("Storage path escapes base directory");
        }
        return resolved;
    }

    private void validateDirectory(String directory) {
        if (directory == null || !DIRECTORY_PATTERN.matcher(directory).matches()) {
            throw new IllegalArgumentException("Storage directory must be a single safe path segment");
        }
    }

    private long validateExpiry(Duration expiry) {
        if (expiry == null || expiry.isZero() || expiry.isNegative()) {
            throw new IllegalArgumentException("URL expiry must be positive");
        }
        if (expiry.compareTo(MAX_URL_EXPIRY) > 0) {
            throw new IllegalArgumentException("URL expiry must not exceed seven days");
        }
        return expiry.toSeconds();
    }

    private String computeSignature(String storageKey, long expiresAt) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(signingSecret, HMAC_ALGORITHM));
            byte[] payload = (storageKey + ":" + expiresAt).getBytes(StandardCharsets.UTF_8);
            byte[] digest = mac.doFinal(payload);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException | InvalidKeyException exception) {
            throw new StorageException("Could not sign file URL", exception);
        }
    }

    private MediaType resolveMediaType(String storageKey) {
        int dotIndex = storageKey.lastIndexOf('.');
        if (dotIndex >= 0) {
            String ext = storageKey.substring(dotIndex).toLowerCase();
            MediaType mapped = MEDIA_TYPE_BY_EXTENSION.get(ext);
            if (mapped != null) {
                return mapped;
            }
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }

    /**
     * Readable file resource and its resolved HTTP media type.
     *
     * @param resource file resource on disk
     * @param mediaType resolved content type
     */
    public record StoredFile(Resource resource, MediaType mediaType) {
    }
}
