package lk.homefix.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Validated request to exchange a refresh token for a new token pair.
 *
 * @param refreshToken opaque refresh credential issued by HomeFix
 */
public record RefreshRequest(
        @NotBlank
        @Size(max = 128)
        String refreshToken
) {
}
