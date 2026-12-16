package lk.homefix.technician.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lk.homefix.common.BaseEntity;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

/**
 * One recurring weekly work window for a technician profile.
 *
 * <p>Separate rows allow multiple windows on the same weekday. Window overlap
 * is checked when availability is managed; this entity and the database both
 * reject windows whose end is not after their start.</p>
 */
@Entity
@Table(name = "technician_availability")
public class TechnicianAvailability extends BaseEntity {

    @Column(name = "technician_id", nullable = false, updatable = false)
    private UUID technicianId;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 9)
    private DayOfWeek dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    /**
     * Creates an empty weekly availability window for JPA.
     */
    protected TechnicianAvailability() {
    }

    /**
     * Creates a recurring work window that ends after it starts.
     *
     * @param technicianId UUID of the owning technician profile
     * @param dayOfWeek weekday on which the window recurs
     * @param startTime local start time
     * @param endTime local end time
     * @throws IllegalArgumentException if endTime is not after startTime
     */
    public TechnicianAvailability(UUID technicianId, DayOfWeek dayOfWeek, LocalTime startTime,
                                  LocalTime endTime) {
        this.technicianId = technicianId;
        this.dayOfWeek = dayOfWeek;
        setWindow(startTime, endTime);
    }

    /**
     * Returns the owning technician profile UUID.
     *
     * @return technician profile UUID
     */
    public UUID getTechnicianId() {
        return technicianId;
    }

    /**
     * Returns the weekday on which this window recurs.
     *
     * @return weekday
     */
    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    /**
     * Changes the weekday on which this window recurs.
     *
     * @param dayOfWeek new weekday
     */
    public void setDayOfWeek(DayOfWeek dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    /**
     * Returns the local start time of this window.
     *
     * @return start time
     */
    public LocalTime getStartTime() {
        return startTime;
    }

    /**
     * Returns the local end time of this window.
     *
     * @return end time
     */
    public LocalTime getEndTime() {
        return endTime;
    }

    /**
     * Replaces both endpoints after validating the window as a unit.
     *
     * @param startTime local start time
     * @param endTime local end time
     * @throws IllegalArgumentException if endTime is not after startTime
     */
    public void setWindow(LocalTime startTime, LocalTime endTime) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Availability end time must be after start time");
        }
        this.startTime = startTime;
        this.endTime = endTime;
    }
}
