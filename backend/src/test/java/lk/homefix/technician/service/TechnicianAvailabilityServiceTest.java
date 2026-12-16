package lk.homefix.technician.service;

import lk.homefix.common.exception.ValidationException;
import lk.homefix.technician.domain.TechnicianAvailability;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.dto.TechnicianAvailabilityWindowRequest;
import lk.homefix.technician.dto.UpsertTechnicianAvailabilityRequest;
import lk.homefix.technician.repo.TechnicianAvailabilityRepository;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.lang.reflect.Field;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies weekly schedule replacement and overlap rules.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianAvailabilityServiceTest {

    @Mock
    private TechnicianProfileRepository technicianProfileRepository;

    @Mock
    private TechnicianAvailabilityRepository technicianAvailabilityRepository;

    /**
     * Rejects intersecting windows on one weekday without deleting the saved schedule.
     */
    @Test
    @DisplayName("overlapping same-day windows are rejected before replacement")
    void rejectsOverlappingWindowsBeforeDeletingSavedRows() throws Exception {
        UUID userId = UUID.fromString("a9508eba-d5bb-4508-b40a-2423470372bd");
        UUID profileId = UUID.fromString("355deead-97ee-4d68-a0b0-af134eb625d1");
        when(technicianProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(profile(userId, profileId)));
        var request = new UpsertTechnicianAvailabilityRequest(List.of(
                window(DayOfWeek.MONDAY, "09:00", "12:00"),
                window(DayOfWeek.MONDAY, "11:30", "13:00")
        ));

        assertThatThrownBy(() -> service().replaceOwnAvailability(userId, request))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Availability windows overlap on MONDAY");

        verify(technicianAvailabilityRepository, never()).deleteAllByTechnicianId(profileId);
        verify(technicianAvailabilityRepository, never()).saveAll(anyList());
    }

    /**
     * Allows back-to-back windows and returns the replaced schedule in stable order.
     */
    @Test
    @DisplayName("adjacent windows are accepted and replace the saved schedule")
    void acceptsAdjacentWindows() throws Exception {
        UUID userId = UUID.fromString("a9508eba-d5bb-4508-b40a-2423470372bd");
        UUID profileId = UUID.fromString("355deead-97ee-4d68-a0b0-af134eb625d1");
        when(technicianProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(profile(userId, profileId)));
        when(technicianAvailabilityRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        var request = new UpsertTechnicianAvailabilityRequest(List.of(
                window(DayOfWeek.TUESDAY, "09:00", "12:00"),
                window(DayOfWeek.MONDAY, "12:00", "14:00"),
                window(DayOfWeek.MONDAY, "09:00", "12:00")
        ));

        var responses = service().replaceOwnAvailability(userId, request);

        assertThat(responses)
                .extracting(response -> response.dayOfWeek())
                .containsExactly(DayOfWeek.MONDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY);
        assertThat(responses.get(0).startTime()).isEqualTo(LocalTime.of(9, 0));
        verify(technicianAvailabilityRepository).deleteAllByTechnicianId(profileId);
        verify(technicianAvailabilityRepository).saveAll(anyList());
    }

    /**
     * Rejects a single window whose end is not after its start.
     */
    @Test
    @DisplayName("window with end before start is rejected")
    void rejectsInvalidWindow() throws Exception {
        UUID userId = UUID.fromString("a9508eba-d5bb-4508-b40a-2423470372bd");
        UUID profileId = UUID.fromString("355deead-97ee-4d68-a0b0-af134eb625d1");
        when(technicianProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(profile(userId, profileId)));

        assertThatThrownBy(() -> service().replaceOwnAvailability(
                userId,
                new UpsertTechnicianAvailabilityRequest(List.of(
                        window(DayOfWeek.WEDNESDAY, "15:00", "09:00")
                ))
        )).isInstanceOf(ValidationException.class)
                .hasMessage("Availability end time must be after start time");
        verify(technicianAvailabilityRepository, never()).deleteAllByTechnicianId(profileId);
    }

    private TechnicianAvailabilityService service() {
        return new TechnicianAvailabilityService(
                technicianProfileRepository,
                technicianAvailabilityRepository
        );
    }

    private TechnicianAvailabilityWindowRequest window(DayOfWeek day, String start, String end) {
        return new TechnicianAvailabilityWindowRequest(
                day,
                LocalTime.parse(start),
                LocalTime.parse(end)
        );
    }

    private TechnicianProfile profile(UUID userId, UUID profileId) throws Exception {
        TechnicianProfile profile = new TechnicianProfile(userId, "Technician", null, 2);
        Field idField = lk.homefix.common.BaseEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(profile, profileId);
        return profile;
    }
}
