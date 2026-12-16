package lk.homefix.auth.dto;

import lk.homefix.user.domain.User;

import java.time.Instant;

/**
 * Internal result of issuing or rotating a refresh credential.
 *
 * @param user authenticated account associated with the token
 * @param refreshToken newly issued raw refresh token, returned only to the caller
 * @param expiresAt expiry instant of the new token
 */
public record RefreshTokenRotation(User user, String refreshToken, Instant expiresAt) {
}
