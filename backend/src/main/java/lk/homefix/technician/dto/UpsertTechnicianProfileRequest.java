package lk.homefix.technician.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Editable fields for the authenticated technician's public profile.
 *
 * @param displayName customer-facing profile name
 * @param bio optional professional summary
 * @param experienceYears years of relevant work experience
 */
public record UpsertTechnicianProfileRequest(
        @NotBlank(message = "Display name is required")
        @Size(max = 255, message = "Display name must not exceed 255 characters")
        String displayName,

        @Size(max = 5000, message = "Bio must not exceed 5000 characters")
        String bio,

        @Min(value = 0, message = "Experience years cannot be negative")
        int experienceYears
) {
}
