package lk.homefix.storage.service;

import lk.homefix.common.exception.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies the upload media-type allowlist and 5 MB boundary.
 */
class UploadValidatorTest {

    private final UploadValidator validator = new UploadValidator();

    /**
     * Accepts supported images and PDF documents up to the exact size limit.
     */
    @Test
    @DisplayName("supported images and PDF documents within 5 MB are accepted")
    void acceptsSupportedUploads() {
        assertThatCode(() -> validator.validate(UploadCategory.IMAGE, 1, "image/jpeg"))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(UploadCategory.IMAGE, 5L * 1024 * 1024, "image/png"))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(UploadCategory.IMAGE, 1024, "image/webp; charset=binary"))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(UploadCategory.DOCUMENT, 2048, "application/pdf"))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(UploadCategory.DOCUMENT, 2048, "image/png"))
                .doesNotThrowAnyException();
    }

    /**
     * Rejects unsupported, absent and category-incompatible media types.
     */
    @Test
    @DisplayName("unsupported content types are rejected")
    void rejectsUnsupportedContentTypes() {
        assertThatThrownBy(() -> validator.validate(UploadCategory.IMAGE, 10, "application/pdf"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> validator.validate(UploadCategory.DOCUMENT, 10, "text/html"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> validator.validate(UploadCategory.IMAGE, 10, null))
                .isInstanceOf(ValidationException.class);
    }

    /**
     * Rejects empty and oversized files, while accepting the maximum allowed size.
     */
    @Test
    @DisplayName("uploads over 5 MB or empty uploads are rejected")
    void rejectsInvalidSizes() {
        assertThatThrownBy(() -> validator.validate(UploadCategory.IMAGE, 0, "image/jpeg"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> validator.validate(UploadCategory.IMAGE, 5L * 1024 * 1024 + 1, "image/jpeg"))
                .isInstanceOf(ValidationException.class);
    }
}
