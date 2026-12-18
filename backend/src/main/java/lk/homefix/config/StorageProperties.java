package lk.homefix.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Local filesystem directory and HMAC signing secret for stored uploads.
 *
 * @param dir base directory path where uploaded files are stored
 * @param fileSecret HMAC-SHA256 secret used to sign and verify temporary file URLs
 */
@Validated
@ConfigurationProperties(prefix = "homefix.storage")
public record StorageProperties(
        @NotBlank String dir,
        @NotBlank String fileSecret
) {
}
