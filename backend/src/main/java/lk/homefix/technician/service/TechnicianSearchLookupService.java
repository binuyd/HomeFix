package lk.homefix.technician.service;

import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.dto.CandidateServiceArea;
import lk.homefix.technician.dto.PublicTechnicianResponse;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import lk.homefix.technician.repo.TechnicianServiceAreaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Cross-module lookup facade exposing approved technician profiles and candidate service areas
 * to the search module without leaking technician repositories or JPA entities.
 */
@Service
public class TechnicianSearchLookupService {

    private final TechnicianServiceAreaRepository technicianServiceAreaRepository;
    private final TechnicianProfileRepository technicianProfileRepository;

    /**
     * Creates the technician search lookup facade.
     *
     * @param technicianServiceAreaRepository service-area persistence port
     * @param technicianProfileRepository technician-profile persistence port
     */
    public TechnicianSearchLookupService(
            TechnicianServiceAreaRepository technicianServiceAreaRepository,
            TechnicianProfileRepository technicianProfileRepository
    ) {
        this.technicianServiceAreaRepository = technicianServiceAreaRepository;
        this.technicianProfileRepository = technicianProfileRepository;
    }

    /**
     * Finds pre-filtered candidate service areas for approved technicians offering {@code categoryId}
     * within the conservative bounding box around {@code (centerLat, centerLng)}.
     *
     * @param categoryId requested service category UUID
     * @param centerLat property latitude in degrees
     * @param centerLng property longitude in degrees
     * @param boundingRadiusKm radius in kilometres used to compute the SQL bounding box
     * @param maxCandidates maximum number of service-area rows to return
     * @return pre-filtered candidate service areas
     */
    @Transactional(readOnly = true)
    public List<CandidateServiceArea> findCandidateServiceAreas(
            UUID categoryId,
            double centerLat,
            double centerLng,
            double boundingRadiusKm,
            int maxCandidates
    ) {
        return technicianServiceAreaRepository
                .findCandidatesInBoundingBox(
                        VerificationStatus.APPROVED,
                        categoryId,
                        centerLat,
                        centerLng,
                        boundingRadiusKm,
                        PageRequest.of(0, maxCandidates)
                )
                .stream()
                .map(CandidateServiceArea::from)
                .toList();
    }

    /**
     * Loads public-safe approved technician profiles for the supplied profile UUIDs.
     *
     * @param technicianIds eligible technician profile UUIDs
     * @return map from technician profile UUID to public-safe profile DTO
     */
    @Transactional(readOnly = true)
    public Map<UUID, PublicTechnicianResponse> getApprovedProfilesByIds(Collection<UUID> technicianIds) {
        if (technicianIds == null || technicianIds.isEmpty()) {
            return Map.of();
        }
        return technicianProfileRepository
                .findAllByIdInAndVerificationStatus(technicianIds, VerificationStatus.APPROVED)
                .stream()
                .map(PublicTechnicianResponse::from)
                .collect(Collectors.toMap(PublicTechnicianResponse::id, Function.identity()));
    }
}
