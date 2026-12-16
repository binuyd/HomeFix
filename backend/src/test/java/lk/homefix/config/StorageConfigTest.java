package lk.homefix.config;

import io.minio.MinioClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the configured storage properties can build a MinIO client without network access.
 */
class StorageConfigTest {

    /**
     * Builds the SDK client from an explicit endpoint and credential set.
     */
    @Test
    @DisplayName("MinIO client configuration builds from endpoint and credentials")
    void buildsClientFromStorageProperties() {
        StorageProperties properties = new StorageProperties(
                URI.create("http://localhost:9000"),
                "homefix-test",
                "test-access",
                "test-secret"
        );

        MinioClient client = new StorageConfig().minioClient(properties);

        assertThat(client).isNotNull();
        assertThat(properties.bucket()).isEqualTo("homefix-test");
    }
}
