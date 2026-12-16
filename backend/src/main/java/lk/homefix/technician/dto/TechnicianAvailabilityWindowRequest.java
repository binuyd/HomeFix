package lk.homefix.technician.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * One recurring weekday time window in an availability replacement request.
 *
 * @param dayOfWeek weekday on which this window recurs
 * @param startTime local start time
 * @param endTime local end time
 */
public record TechnicianAvailabilityWindowRequest(
        @NotNull(message = "Day of week is required")
        DayOfWeek dayOfWeek,

        @NotNull(message = "Start time is required")
        LocalTime startTime,

        @NotNull(message = "End time is required")
        LocalTime endTime
) {

    /**
     * Checks that a complete window ends strictly after its start.
     *
     * @return true when times are missing and their required checks report that, or end is later
     */
    @AssertTrue(message = "Availability end time must be after start time")
    public boolean isEndAfterStart() {
        return startTime == null || endTime == null || endTime.isAfter(startTime);
    }
}
