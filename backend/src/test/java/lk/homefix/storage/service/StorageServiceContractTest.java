package lk.homefix.storage.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies callers can use the storage contract for key and URL operations.
 */
class StorageServiceContractTest {

    /**
     * Upload returns a persisted key and generated short-lived URL.
     */
    @Test
    @DisplayName("upload key and short-lived URL contract is usable")
    void supportsUploadAndSignedUrl() throws Exception {
        StorageService storageService = mock(StorageService.class);
        ByteArrayInputStream content = new ByteArrayInputStream("image".getBytes());
        URI signedUrl = URI.create("/api/v1/files/repairs/random-object-id.webp?expires=12345&sig=abc");
        when(storageService.upload(eq("repairs"), eq(UploadCategory.IMAGE), any(), eq(5L), eq("image/webp")))
                .thenReturn("repairs/random-object-id.webp");
        when(storageService.getUrl("repairs/random-object-id.webp", Duration.ofMinutes(15)))
                .thenReturn(signedUrl);

        String storageKey = storageService.upload(
                "repairs",
                UploadCategory.IMAGE,
                content,
                5L,
                "image/webp"
        );
        URI url = storageService.getUrl(storageKey, Duration.ofMinutes(15));
        storageService.delete(storageKey);

        assertThat(storageKey).isEqualTo("repairs/random-object-id.webp");
        assertThat(url).isEqualTo(signedUrl);
        verify(storageService).delete("repairs/random-object-id.webp");
    }
}
