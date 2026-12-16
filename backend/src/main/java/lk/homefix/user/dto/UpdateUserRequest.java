package lk.homefix.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Editable fields for the authenticated user's profile.
 *
 * @param fullName account display name
 * @param phone optional contact phone number
 */
public record UpdateUserRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 255, message = "Full name must be between 2 and 255 characters")
        String fullName,

        @Size(max = 32, message = "Phone number must not exceed 32 characters")
        @Pattern(regexp = "^\\+?[0-9 ()-]*$", message = "Phone number contains invalid characters")
        String phone
) {
}
