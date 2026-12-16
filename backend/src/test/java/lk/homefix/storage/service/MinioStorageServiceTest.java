package lk.homefix.storage.service;

import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lk.homefix.config.StorageProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.security.InvalidKeyException;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Verifies MinIO storage key generation, URL expiry bounds and provider error handling.
 */
@ExtendWith(MockitoExtension.class)
class MinioStorageServiceTest {

    private static final String BUCKET = "homefix";

    @Mock
    private MinioClient minioClient;

    /**
     * Upload generates a unique storage key and sends content metadata to MinIO.
     */
    @Test
    @DisplayName("upload uses random key and configured bucket")
    void uploadsWithRandomizedKey() throws Exception {
        MinioStorageService service = service();
        ByteArrayInputStream content = new ByteArrayInputStream(new byte[]{1, 2, 3});

        String firstKey = service.upload("repairs", UploadCategory.IMAGE, content, 3, "image/png");
        String secondKey = service.upload(
                "repairs",
                UploadCategory.IMAGE,
                new ByteArrayInputStream(new byte[]{4}),
                1,
                "image/png"
        );

        assertThat(firstKey).startsWith("repairs/");
        assertThat(UUID.fromString(firstKey.substring("repairs/".length()))).isNotNull();
        assertThat(secondKey).isNotEqualTo(firstKey);

        ArgumentCaptor<PutObjectArgs> argsCaptor = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient, org.mockito.Mockito.times(2)).putObject(argsCaptor.capture());
        assertThat(argsCaptor.getAllValues())
                .allSatisfy(args -> {
                    assertThat(args.bucket()).isEqualTo(BUCKET);
                    assertThat(args.object()).startsWith("repairs/");
                    assertThat(args.contentType()).isEqualTo("image/png");
                });
    }

    /**
     * Generates a signed URL with the requested bounded expiry and deletes by key.
     */
    @Test
    @DisplayName("presigned URL and delete use configured bucket and generated key")
    void signsAndDeletesGeneratedKey() throws Exception {
        MinioStorageService service = service();
        String key = "repairs/550e8400-e29b-41d4-a716-446655440000";
        when(minioClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class)))
                .thenReturn("https://storage.example.test/homefix/" + key);

        URI url = service.getUrl(key, Duration.ofMinutes(15));
        service.delete(key);

        assertThat(url).isEqualTo(URI.create("https://storage.example.test/homefix/" + key));
        ArgumentCaptor<GetPresignedObjectUrlArgs> urlArgs =
                ArgumentCaptor.forClass(GetPresignedObjectUrlArgs.class);
        verify(minioClient).getPresignedObjectUrl(urlArgs.capture());
        assertThat(urlArgs.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(urlArgs.getValue().object()).isEqualTo(key);
        assertThat(urlArgs.getValue().expiry()).isEqualTo(900);

        ArgumentCaptor<RemoveObjectArgs> deleteArgs = ArgumentCaptor.forClass(RemoveObjectArgs.class);
        verify(minioClient).removeObject(deleteArgs.capture());
        assertThat(deleteArgs.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(deleteArgs.getValue().object()).isEqualTo(key);
    }

    /**
     * Rejects traversal-like directories, invalid keys and unsafe signed URL lifetimes.
     */
    @Test
    @DisplayName("unsafe directory, key and URL expiry are rejected")
    void rejectsUnsafeStorageInputs() {
        MinioStorageService service = service();

        assertThatThrownBy(() -> service.upload(
                "../private",
                UploadCategory.IMAGE,
                new ByteArrayInputStream(new byte[0]),
                1,
                "image/png"
        ))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.getUrl("../private/object", Duration.ofMinutes(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.getUrl(
                "repairs/550e8400-e29b-41d4-a716-446655440000",
                Duration.ofDays(8)
        )).isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Rejects unsupported and oversized files before any provider request is made.
     */
    @Test
    @DisplayName("invalid uploads are rejected before reaching MinIO")
    void rejectsInvalidUploadsBeforeStorageWrite() {
        MinioStorageService service = service();

        assertThatThrownBy(() -> service.upload(
                "documents",
                UploadCategory.DOCUMENT,
                new ByteArrayInputStream(new byte[]{1}),
                1,
                "text/html"
        )).isInstanceOf(lk.homefix.common.exception.ValidationException.class);

        assertThatThrownBy(() -> service.upload(
                "repairs",
                UploadCategory.IMAGE,
                new ByteArrayInputStream(new byte[]{1}),
                5L * 1024 * 1024 + 1,
                "image/jpeg"
        )).isInstanceOf(lk.homefix.common.exception.ValidationException.class);

        verifyNoInteractions(minioClient);
    }

    /**
     * Reports MinIO failures as explicit storage errors without swallowing the cause.
     */
    @Test
    @DisplayName("MinIO upload errors are surfaced as storage exceptions")
    void reportsProviderFailure() throws Exception {
        MinioStorageService service = service();
        doThrow(new InvalidKeyException("storage unavailable"))
                .when(minioClient)
                .putObject(any(PutObjectArgs.class));

        assertThatThrownBy(() -> service.upload(
                "repairs",
                UploadCategory.IMAGE,
                new ByteArrayInputStream(new byte[]{1}),
                1,
                "image/png"
        )).isInstanceOf(StorageException.class)
                .hasCauseInstanceOf(InvalidKeyException.class);
    }

    private MinioStorageService service() {
        return new MinioStorageService(
                minioClient,
                new StorageProperties(
                        URI.create("http://localhost:9000"),
                        BUCKET,
                        "access",
                        "secret"
                ),
                new UploadValidator()
        );
    }
}
