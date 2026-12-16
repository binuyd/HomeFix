package lk.homefix.auth.dto;

import lk.homefix.user.domain.Role;

import java.time.Instant;
import java.util.UUID;

/**
 * Validated identity claims extracted from a HomeFix access token.
 *
 * @param subject account UUID
 * @param email normalized account email
 * @param role account role
 * @param issuedAt token issue time
 * @param expiresAt token expiration time
 */
public record AccessTokenClaims(
        UUID subject,
        String email,
        Role role,
        Instant issuedAt,
        Instant expiresAt
) {
}
