package lk.homefix.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

/**
 * Required endpoint and credentials for the S3-compatible object store.
 *
 * @param endpoint MinIO or S3-compatible service endpoint
 * @param bucket object bucket used by HomeFix
 * @param accessKey service access key
 * @param secretKey service secret key
 */
@Validated
@ConfigurationProperties(prefix = "homefix.storage")
public record StorageProperties(
        @NotNull URI endpoint,
        @NotBlank String bucket,
        @NotBlank String accessKey,
        @NotBlank String secretKey
) {
}
