package lk.homefix.storage.web;

import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.config.StorageProperties;
import lk.homefix.storage.service.LocalFileStorageService;
import lk.homefix.storage.service.UploadCategory;
import lk.homefix.storage.service.UploadValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises {@link FileController} signed URL streaming, expiry rejection, tampering rejection,
 * and path-traversal protection.
 */
class FileControllerTest {

    private static final String TEST_SECRET = "test-only-homefix-file-secret-with-at-least-32-bytes";

    @TempDir
    Path tempDir;

    private LocalFileStorageService storageService;
    private MockMvc mockMvc;

    /**
     * Sets up standalone MVC with {@link RestExceptionHandler} and a fixed-clock storage service.
     */
    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(Instant.now(), ZoneOffset.UTC);
        storageService = new LocalFileStorageService(
                new StorageProperties(tempDir.toString(), TEST_SECRET),
                new UploadValidator(),
                fixedClock
        );
        mockMvc = MockMvcBuilders
                .standaloneSetup(new FileController(storageService))
                .setControllerAdvice(new RestExceptionHandler())
                .build();
    }

    /**
     * Valid signed link streams the stored file with its expected content type.
     */
    @Test
    @DisplayName("GET signed file link returns 200 and file bytes")
    void streamsValidSignedFile() throws Exception {
        byte[] content = new byte[]{7, 8, 9};
        String key = storageService.upload(
                "repairs",
                UploadCategory.IMAGE,
                new ByteArrayInputStream(content),
                content.length,
                "image/jpeg"
        );
        URI signedUrl = storageService.getUrl(key, Duration.ofMinutes(5));

        mockMvc.perform(get(signedUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(content));
    }

    /**
     * Tampered signature returns 403 Forbidden.
     */
    @Test
    @DisplayName("GET with tampered signature returns 403")
    void rejectsTamperedSignature() throws Exception {
        byte[] content = new byte[]{7, 8, 9};
        String key = storageService.upload(
                "repairs",
                UploadCategory.IMAGE,
                new ByteArrayInputStream(content),
                content.length,
                "image/png"
        );
        URI signedUrl = storageService.getUrl(key, Duration.ofMinutes(5));

        mockMvc.perform(get(signedUrl.toString() + "tampered"))
                .andExpect(status().isForbidden());
    }

    /**
     * Expired signed link returns 403 Forbidden.
     */
    @Test
    @DisplayName("GET with expired link returns 403")
    void rejectsExpiredLink() throws Exception {
        byte[] content = new byte[]{7, 8, 9};
        String key = storageService.upload(
                "documents",
                UploadCategory.DOCUMENT,
                new ByteArrayInputStream(content),
                content.length,
                "application/pdf"
        );
        long pastExpiry = Instant.now().minusSeconds(60).getEpochSecond();

        mockMvc.perform(get("/api/v1/files/" + key)
                        .param("expires", String.valueOf(pastExpiry))
                        .param("sig", "anything"))
                .andExpect(status().isForbidden());
    }

    /**
     * Path traversal attempt in the request URI is rejected with 400 Bad Request.
     */
    @Test
    @DisplayName("GET with path traversal is rejected")
    void rejectsPathTraversal() throws Exception {
        long futureExpiry = Instant.now().plusSeconds(300).getEpochSecond();

        mockMvc.perform(get("/api/v1/files/repairs/../../etc/passwd")
                        .param("expires", String.valueOf(futureExpiry))
                        .param("sig", "anything"))
                .andExpect(status().isBadRequest());
    }
}
