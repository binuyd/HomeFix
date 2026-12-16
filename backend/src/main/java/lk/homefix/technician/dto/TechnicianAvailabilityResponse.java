package lk.homefix.technician.dto;

import lk.homefix.technician.domain.TechnicianAvailability;
import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * One saved recurring weekly availability window.
 *
 * @param dayOfWeek weekday on which this window recurs
 * @param startTime local start time
 * @param endTime local end time
 */
public record TechnicianAvailabilityResponse(
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime
) {

    /**
     * Maps a saved schedule row to its API representation.
     *
     * @param availability persisted technician availability window
     * @return response-safe schedule window
     */
    public static TechnicianAvailabilityResponse from(TechnicianAvailability availability) {
        return new TechnicianAvailabilityResponse(
                availability.getDayOfWeek(),
                availability.getStartTime(),
                availability.getEndTime()
        );
    }
}
