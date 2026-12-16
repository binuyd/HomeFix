package lk.homefix.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.homefix.user.domain.Role;

/**
 * Validated input for creating a customer or technician account.
 *
 * <p>Authorization of requested roles belongs in the registration service; input
 * validation alone must not be used to grant an administrative role.</p>
 *
 * @param email account email address
 * @param password plaintext password supplied for BCrypt hashing
 * @param fullName user's display name
 * @param phone optional contact phone number
 * @param role requested non-administrative account role
 */
public record RegisterRequest(
        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotBlank
        @Size(min = 8, max = 72)
        String password,

        @NotBlank
        @Size(max = 255)
        String fullName,

        @Size(max = 32)
        String phone,

        @NotNull
        Role role
) {
}
