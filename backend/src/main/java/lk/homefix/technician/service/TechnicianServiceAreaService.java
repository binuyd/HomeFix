package lk.homefix.technician.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.TechnicianServiceArea;
import lk.homefix.technician.dto.TechnicianServiceAreaResponse;
import lk.homefix.technician.dto.UpsertTechnicianServiceAreaRequest;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import lk.homefix.technician.repo.TechnicianServiceAreaRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

/**
 * Own-area CRUD operations for technician onboarding.
 */
@Service
@PreAuthorize("hasRole('TECHNICIAN')")
public class TechnicianServiceAreaService {

    private final TechnicianProfileRepository technicianProfileRepository;
    private final TechnicianServiceAreaRepository technicianServiceAreaRepository;

    /**
     * Creates service-area operations with profile and area persistence ports.
     *
     * @param technicianProfileRepository resolves the profile owned by the caller
     * @param technicianServiceAreaRepository persists service-area rows
     */
    public TechnicianServiceAreaService(
            TechnicianProfileRepository technicianProfileRepository,
            TechnicianServiceAreaRepository technicianServiceAreaRepository
    ) {
        this.technicianProfileRepository = technicianProfileRepository;
        this.technicianServiceAreaRepository = technicianServiceAreaRepository;
    }

    /**
     * Lists areas belonging to the authenticated technician.
     *
     * @param userId account UUID from the validated JWT principal
     * @return the owner's service areas, sorted by label
     * @throws NotFoundException if the technician profile has not been created
     */
    @Transactional(readOnly = true)
    public List<TechnicianServiceAreaResponse> listOwnAreas(UUID userId) {
        TechnicianProfile profile = findOwnProfile(userId);
        return technicianServiceAreaRepository
                .findAllByTechnicianIdOrderByLabelAsc(profile.getId())
                .stream()
                .map(TechnicianServiceAreaResponse::from)
                .toList();
    }

    /**
     * Adds one declared area to the authenticated technician's profile.
     *
     * @param userId account UUID from the validated JWT principal
     * @param request validated area label, coordinates and radius
     * @return created owner-only service-area representation
     * @throws NotFoundException if the technician profile has not been created
     */
    @Transactional
    public TechnicianServiceAreaResponse createOwnArea(
            UUID userId,
            UpsertTechnicianServiceAreaRequest request
    ) {
        TechnicianProfile profile = findOwnProfile(userId);
        TechnicianServiceArea area = new TechnicianServiceArea(
                profile.getId(),
                request.label().trim(),
                request.baseLat(),
                request.baseLng(),
                request.radiusKm()
        );
        return TechnicianServiceAreaResponse.from(technicianServiceAreaRepository.save(area));
    }

    /**
     * Replaces editable details on one area owned by the authenticated technician.
     *
     * @param userId account UUID from the validated JWT principal
     * @param areaId service-area UUID
     * @param request validated replacement fields
     * @return updated owner-only service-area representation
     * @throws NotFoundException if the profile or an owned area does not exist
     */
    @Transactional
    public TechnicianServiceAreaResponse updateOwnArea(
            UUID userId,
            UUID areaId,
            UpsertTechnicianServiceAreaRequest request
    ) {
        TechnicianProfile profile = findOwnProfile(userId);
        TechnicianServiceArea area = findOwnedArea(areaId, profile.getId());
        area.setLabel(request.label().trim());
        area.setBaseLat(request.baseLat());
        area.setBaseLng(request.baseLng());
        area.setRadiusKm(request.radiusKm());
        return TechnicianServiceAreaResponse.from(technicianServiceAreaRepository.save(area));
    }

    /**
     * Deletes one area only when it belongs to the authenticated technician.
     *
     * @param userId account UUID from the validated JWT principal
     * @param areaId service-area UUID
     * @throws NotFoundException if the profile or an owned area does not exist
     */
    @Transactional
    public void deleteOwnArea(UUID userId, UUID areaId) {
        TechnicianProfile profile = findOwnProfile(userId);
        TechnicianServiceArea area = findOwnedArea(areaId, profile.getId());
        technicianServiceAreaRepository.delete(area);
    }

    private TechnicianProfile findOwnProfile(UUID userId) {
        return technicianProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Technician profile was not found"));
    }

    private TechnicianServiceArea findOwnedArea(UUID areaId, UUID profileId) {
        // Ownership check: filtering by profile UUID prevents cross-technician area access.
        return technicianServiceAreaRepository.findByIdAndTechnicianId(areaId, profileId)
                .orElseThrow(() -> new NotFoundException("Technician service area was not found"));
    }
}
