package lk.homefix.technician.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Replacement weekly schedule for one technician profile.
 *
 * @param windows work windows to save; an empty list clears the current schedule
 */
public record UpsertTechnicianAvailabilityRequest(
        @NotNull(message = "Availability windows are required")
        List<@Valid TechnicianAvailabilityWindowRequest> windows
) {
}
