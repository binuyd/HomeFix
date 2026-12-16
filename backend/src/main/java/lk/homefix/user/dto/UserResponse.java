package lk.homefix.user.dto;

import lk.homefix.user.domain.User;
import lk.homefix.user.domain.Role;

import java.util.UUID;

/**
 * Safe user representation for API responses.
 *
 * <p>Authentication secrets are intentionally excluded so a response cannot
 * serialize a stored password hash.</p>
 *
 * @param id account UUID
 * @param email account email address
 * @param fullName user's display name
 * @param phone optional contact phone number
 * @param role application authorization role
 */
public record UserResponse(
        UUID id,
        String email,
        String fullName,
        String phone,
        Role role
) {

    /**
     * Maps a persisted user to its safe API representation.
     *
     * @param user persisted user account
     * @return response containing public account fields only
     */
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getRole()
        );
    }
}
