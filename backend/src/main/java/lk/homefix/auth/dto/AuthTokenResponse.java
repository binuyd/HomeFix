package lk.homefix.auth.dto;

import lk.homefix.user.dto.UserResponse;

/**
 * Authentication response containing bearer credentials and safe account details.
 *
 * @param accessToken short-lived signed access token
 * @param refreshToken opaque refresh token to exchange for a new token pair
 * @param tokenType authorization scheme for the access token
 * @param user safe representation of the authenticated account
 */
public record AuthTokenResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        UserResponse user
) {
}
