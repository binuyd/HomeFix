package lk.homefix.technician.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.common.exception.ValidationException;
import lk.homefix.technician.domain.TechnicianAvailability;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.dto.TechnicianAvailabilityResponse;
import lk.homefix.technician.dto.TechnicianAvailabilityWindowRequest;
import lk.homefix.technician.dto.UpsertTechnicianAvailabilityRequest;
import lk.homefix.technician.repo.TechnicianAvailabilityRepository;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Validates and replaces a technician's recurring weekly availability.
 */
@Service
@PreAuthorize("hasRole('TECHNICIAN')")
public class TechnicianAvailabilityService {

    private final TechnicianProfileRepository technicianProfileRepository;
    private final TechnicianAvailabilityRepository technicianAvailabilityRepository;

    /**
     * Creates availability operations with profile and schedule persistence ports.
     *
     * @param technicianProfileRepository resolves the profile owned by the caller
     * @param technicianAvailabilityRepository stores weekly schedule windows
     */
    public TechnicianAvailabilityService(
            TechnicianProfileRepository technicianProfileRepository,
            TechnicianAvailabilityRepository technicianAvailabilityRepository
    ) {
        this.technicianProfileRepository = technicianProfileRepository;
        this.technicianAvailabilityRepository = technicianAvailabilityRepository;
    }

    /**
     * Replaces all weekly windows for the authenticated technician.
     *
     * <p>The full schedule is checked before existing rows are deleted so an
     * overlapping request cannot erase a valid saved schedule.</p>
     *
     * @param userId account UUID from the validated JWT principal
     * @param request replacement weekly windows
     * @return saved windows ordered by weekday and start time
     * @throws NotFoundException if the technician profile has not been created
     * @throws ValidationException if a window is invalid or overlaps another window
     */
    @Transactional
    public List<TechnicianAvailabilityResponse> replaceOwnAvailability(
            UUID userId,
            UpsertTechnicianAvailabilityRequest request
    ) {
        TechnicianProfile profile = technicianProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Technician profile was not found"));
        validateWindows(request.windows());

        List<TechnicianAvailability> entities = request.windows().stream()
                .map(window -> new TechnicianAvailability(
                        profile.getId(),
                        window.dayOfWeek(),
                        window.startTime(),
                        window.endTime()
                ))
                .toList();

        // Replace only after validation succeeds, so an invalid schedule preserves existing rows.
        technicianAvailabilityRepository.deleteAllByTechnicianId(profile.getId());
        List<TechnicianAvailability> saved = technicianAvailabilityRepository.saveAll(entities);
        return saved.stream()
                .sorted(Comparator.comparingInt((TechnicianAvailability item) ->
                                item.getDayOfWeek().getValue())
                        .thenComparing(TechnicianAvailability::getStartTime))
                .map(TechnicianAvailabilityResponse::from)
                .toList();
    }

    private void validateWindows(List<TechnicianAvailabilityWindowRequest> windows) {
        if (windows == null) {
            throw new ValidationException("Availability windows are required");
        }
        List<TechnicianAvailabilityWindowRequest> validated = new ArrayList<>(windows.size());
        for (TechnicianAvailabilityWindowRequest window : windows) {
            if (window == null) {
                throw new ValidationException("Availability window is required");
            }
            if (window.dayOfWeek() == null || window.startTime() == null || window.endTime() == null) {
                throw new ValidationException("Availability weekday and times are required");
            }
            if (!window.endTime().isAfter(window.startTime())) {
                throw new ValidationException("Availability end time must be after start time");
            }
            validated.add(window);
        }

        for (int first = 0; first < validated.size(); first++) {
            for (int second = first + 1; second < validated.size(); second++) {
                TechnicianAvailabilityWindowRequest left = validated.get(first);
                TechnicianAvailabilityWindowRequest right = validated.get(second);
                if (left.dayOfWeek() == right.dayOfWeek()
                        && left.startTime().isBefore(right.endTime())
                        && left.endTime().isAfter(right.startTime())) {
                    throw new ValidationException(
                            "Availability windows overlap on " + left.dayOfWeek()
                    );
                }
            }
        }
    }
}
