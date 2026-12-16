package lk.homefix.storage.service;

import lk.homefix.common.exception.ValidationException;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

/**
 * Enforces the upload size and media-type allowlist before storage writes.
 */
@Component
public class UploadValidator {

    private static final long MAX_UPLOAD_BYTES = 5L * 1024 * 1024;
    private static final Set<String> IMAGE_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    /**
     * Validates upload metadata against the selected use and size limit.
     *
     * <p>Allowlisting types and bounding file size reduces risk from unexpected
     * active content and prevents oversized uploads from exhausting storage.</p>
     *
     * @param category intended image or document use
     * @param contentLength upload size in bytes
     * @param contentType declared media type
     * @throws ValidationException when size or media type is not permitted
     */
    public void validate(UploadCategory category, long contentLength, String contentType) {
        if (category == null) {
            throw new ValidationException("Upload category is required");
        }
        if (contentLength <= 0 || contentLength > MAX_UPLOAD_BYTES) {
            throw new ValidationException("Upload size must be between 1 byte and 5 MB");
        }

        String normalizedContentType = normalizeContentType(contentType);
        boolean accepted = IMAGE_TYPES.contains(normalizedContentType)
                || category == UploadCategory.DOCUMENT && "application/pdf".equals(normalizedContentType);
        if (!accepted) {
            throw new ValidationException("Content type is not allowed for this upload category");
        }
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return "";
        }
        int parameterSeparator = contentType.indexOf(';');
        String mediaType = parameterSeparator >= 0
                ? contentType.substring(0, parameterSeparator)
                : contentType;
        return mediaType.trim().toLowerCase(Locale.ROOT);
    }
}
