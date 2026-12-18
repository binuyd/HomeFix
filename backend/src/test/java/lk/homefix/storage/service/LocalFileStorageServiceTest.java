package lk.homefix.storage.service;

import lk.homefix.common.exception.ForbiddenException;
import lk.homefix.common.exception.NotFoundException;
import lk.homefix.common.exception.ValidationException;
import lk.homefix.config.StorageProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies local-filesystem storage key generation, validation, path-traversal protection,
 * and HMAC-signed URL verification.
 */
class LocalFileStorageServiceTest {

    private static final String TEST_SECRET = "test-only-homefix-file-secret-with-at-least-32-bytes";

    @TempDir
    Path tempDir;

    /**
     * Valid image and document uploads persist under randomized keys inside the configured folder.
     */
    @Test
    @DisplayName("valid image and document uploads succeed with randomized keys")
    void uploadsValidImageAndDocument() throws IOException {
        LocalFileStorageService service = service(Clock.systemUTC());
        byte[] jpegBytes = new byte[]{1, 2, 3, 4};
        byte[] pdfBytes = "%PDF-1.4".getBytes(StandardCharsets.UTF_8);

        String imageKey = service.upload(
                "repairs",
                UploadCategory.IMAGE,
                new ByteArrayInputStream(jpegBytes),
                jpegBytes.length,
                "image/jpeg"
        );
        String docKey = service.upload(
                "documents",
                UploadCategory.DOCUMENT,
                new ByteArrayInputStream(pdfBytes),
                pdfBytes.length,
                "application/pdf"
        );

        assertThat(imageKey).startsWith("repairs/").endsWith(".jpg");
        assertThat(docKey).startsWith("documents/").endsWith(".pdf");
        assertThat(imageKey).isNotEqualTo(docKey);
        assertThat(Files.readAllBytes(tempDir.resolve(imageKey))).isEqualTo(jpegBytes);
        assertThat(Files.readAllBytes(tempDir.resolve(docKey))).isEqualTo(pdfBytes);
    }

    /**
     * Rejects disallowed media types such as PDF for image uploads or HTML.
     */
    @Test
    @DisplayName("wrong media type is rejected")
    void rejectsWrongType() {
        LocalFileStorageService service = service(Clock.systemUTC());
        byte[] payload = "not-an-image".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> service.upload(
                "repairs",
                UploadCategory.IMAGE,
                new ByteArrayInputStream(payload),
                payload.length,
                "application/pdf"
        )).isInstanceOf(ValidationException.class);
    }

    /**
     * Rejects files larger than the 5 MB limit.
     */
    @Test
    @DisplayName("oversize upload is rejected")
    void rejectsOversizeUpload() {
        LocalFileStorageService service = service(Clock.systemUTC());
        long overLimitBytes = 5L * 1024 * 1024 + 1;

        assertThatThrownBy(() -> service.upload(
                "repairs",
                UploadCategory.IMAGE,
                new ByteArrayInputStream(new byte[]{1}),
                overLimitBytes,
                "image/png"
        )).isInstanceOf(ValidationException.class);
    }

    /**
     * Rejects any storage key that attempts to traverse outside the configured base directory.
     */
    @Test
    @DisplayName("path traversal attempts are rejected")
    void rejectsPathTraversal() {
        LocalFileStorageService service = service(Clock.systemUTC());
        long futureExpiry = Instant.now().plusSeconds(300).getEpochSecond();

        assertThatThrownBy(() -> service.getUrl("../outside.jpg", Duration.ofMinutes(5)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.delete("repairs/../../outside.jpg"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.openForRead("repairs/../../etc/passwd", futureExpiry, "sig"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.openForRead("..\\secret.txt", futureExpiry, "sig"))
                .isInstanceOf(ValidationException.class);
    }

    /**
     * Generates a signed URL that opens the stored file when valid, and rejects expired or tampered links.
     */
    @Test
    @DisplayName("signed link works when valid and rejects expired or tampered requests")
    void verifiesSignedUrls() throws IOException {
        Instant fixedNow = Instant.parse("2026-12-18T12:00:00Z");
        Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
        LocalFileStorageService service = service(fixedClock);
        byte[] pngBytes = new byte[]{10, 20, 30};

        String key = service.upload(
                "repairs",
                UploadCategory.IMAGE,
                new ByteArrayInputStream(pngBytes),
                pngBytes.length,
                "image/png"
        );
        URI signedUri = service.getUrl(key, Duration.ofMinutes(5));
        MultiValueMap<String, String> params = UriComponentsBuilder.fromUri(signedUri).build().getQueryParams();
        long expires = Long.parseLong(params.getFirst("expires"));
        String sig = params.getFirst("sig");

        assertThat(signedUri.getPath()).isEqualTo("/api/v1/files/" + key);

        // Valid link returns file resource and PNG media type.
        LocalFileStorageService.StoredFile stored = service.openForRead(key, expires, sig);
        assertThat(stored.mediaType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(stored.resource().getContentAsByteArray()).isEqualTo(pngBytes);

        // Tampered signature is rejected.
        assertThatThrownBy(() -> service.openForRead(key, expires, sig + "tampered"))
                .isInstanceOf(ForbiddenException.class);

        // Expired link is rejected when clock advances past expiry.
        Clock expiredClock = Clock.fixed(fixedNow.plus(Duration.ofMinutes(6)), ZoneOffset.UTC);
        LocalFileStorageService expiredService = service(expiredClock);
        assertThatThrownBy(() -> expiredService.openForRead(key, expires, sig))
                .isInstanceOf(ForbiddenException.class);

        // Deleting the file causes subsequent valid link reads to report not found.
        service.delete(key);
        assertThatThrownBy(() -> service.openForRead(key, expires, sig))
                .isInstanceOf(NotFoundException.class);
    }

    private LocalFileStorageService service(Clock clock) {
        return new LocalFileStorageService(
                new StorageProperties(tempDir.toString(), TEST_SECRET),
                new UploadValidator(),
                clock
        );
    }
}
