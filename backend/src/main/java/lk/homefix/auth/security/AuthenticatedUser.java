package lk.homefix.auth.security;

import lk.homefix.user.domain.Role;

import java.security.Principal;
import java.util.UUID;

/**
 * Minimal authenticated identity placed in the Spring Security context.
 *
 * @param id account UUID
 * @param email normalized account email
 * @param role application role
 */
public record AuthenticatedUser(UUID id, String email, Role role) implements Principal {

    /**
     * Returns the normalized email as the Spring Security principal name.
     *
     * @return account email
     */
    @Override
    public String getName() {
        return email;
    }
}
