package lk.homefix.technician.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Administrator explanation for rejecting a technician application.
 *
 * @param reason required reason shown to the technician
 */
public record RejectTechnicianRequest(
        @NotBlank(message = "A rejection reason is required")
        @Size(max = 2000, message = "Rejection reason must not exceed 2000 characters")
        String reason
) {
}
