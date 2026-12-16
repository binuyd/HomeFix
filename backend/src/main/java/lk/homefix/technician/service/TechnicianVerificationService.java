package lk.homefix.technician.service;

import lk.homefix.common.exception.ConflictException;
import lk.homefix.common.exception.NotFoundException;
import lk.homefix.common.exception.ValidationException;
import lk.homefix.technician.domain.TechnicianDocument;
import lk.homefix.technician.domain.TechnicianDocumentType;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.dto.AdminTechnicianResponse;
import lk.homefix.technician.dto.RejectTechnicianRequest;
import lk.homefix.technician.repo.TechnicianDocumentRepository;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Administrator decisions for technician verification profiles.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
public class TechnicianVerificationService {

    private final TechnicianProfileRepository technicianProfileRepository;
    private final TechnicianDocumentRepository technicianDocumentRepository;

    /**
     * Creates technician verification decisions with profile and document persistence ports.
     *
     * @param technicianProfileRepository technician profile persistence port
     * @param technicianDocumentRepository verification-document persistence port
     */
    public TechnicianVerificationService(
            TechnicianProfileRepository technicianProfileRepository,
            TechnicianDocumentRepository technicianDocumentRepository
    ) {
        this.technicianProfileRepository = technicianProfileRepository;
        this.technicianDocumentRepository = technicianDocumentRepository;
    }

    /**
     * Approves a pending profile or restores a previously suspended technician.
     *
     * <p>Initial approval requires identity evidence and a trade certificate or
     * work proof. The state matrix prevents approving a rejected profile.</p>
     *
     * @param technicianId technician profile UUID
     * @return updated profile summary
     * @throws NotFoundException if the profile does not exist
     * @throws ConflictException if the state transition or evidence requirement fails
     */
    @Transactional
    public AdminTechnicianResponse approve(UUID technicianId) {
        TechnicianProfile profile = findProfile(technicianId);
        requireTransition(profile, VerificationStatus.APPROVED);
        if (profile.getVerificationStatus() == VerificationStatus.PENDING) {
            requireApprovalDocuments(technicianId);
        }

        profile.setVerificationStatus(VerificationStatus.APPROVED);
        profile.setRejectionReason(null);
        profile.setApprovedAt(Instant.now());
        return AdminTechnicianResponse.from(technicianProfileRepository.save(profile));
    }

    /**
     * Rejects a pending technician application with an administrator reason.
     *
     * @param technicianId technician profile UUID
     * @param request required rejection explanation
     * @return updated profile summary
     * @throws NotFoundException if the profile does not exist
     * @throws ConflictException if the current state cannot be rejected
     * @throws ValidationException if the reason is blank
     */
    @Transactional
    public AdminTechnicianResponse reject(UUID technicianId, RejectTechnicianRequest request) {
        TechnicianProfile profile = findProfile(technicianId);
        requireTransition(profile, VerificationStatus.REJECTED);
        if (request.reason() == null || request.reason().isBlank()) {
            throw new ValidationException("A rejection reason is required");
        }

        profile.setVerificationStatus(VerificationStatus.REJECTED);
        profile.setRejectionReason(request.reason().trim());
        profile.setApprovedAt(null);
        return AdminTechnicianResponse.from(technicianProfileRepository.save(profile));
    }

    /**
     * Suspends an approved technician from new customer search results.
     *
     * @param technicianId technician profile UUID
     * @return updated profile summary
     * @throws NotFoundException if the profile does not exist
     * @throws ConflictException if the current state cannot be suspended
     */
    @Transactional
    public AdminTechnicianResponse suspend(UUID technicianId) {
        TechnicianProfile profile = findProfile(technicianId);
        requireTransition(profile, VerificationStatus.SUSPENDED);
        profile.setVerificationStatus(VerificationStatus.SUSPENDED);
        return AdminTechnicianResponse.from(technicianProfileRepository.save(profile));
    }

    private TechnicianProfile findProfile(UUID technicianId) {
        return technicianProfileRepository.findById(technicianId)
                .orElseThrow(() -> new NotFoundException("Technician profile was not found"));
    }

    private void requireTransition(TechnicianProfile profile, VerificationStatus target) {
        // State changes go through the enum matrix so endpoints cannot introduce different rules.
        if (!profile.getVerificationStatus().canTransitionTo(target)) {
            throw new ConflictException(
                    "Technician cannot transition from " + profile.getVerificationStatus() + " to " + target
            );
        }
    }

    private void requireApprovalDocuments(UUID technicianId) {
        List<TechnicianDocument> documents = technicianDocumentRepository
                .findAllByTechnicianIdOrderByCreatedAtDesc(technicianId);
        boolean hasNic = documents.stream().anyMatch(document ->
                document.getType() == TechnicianDocumentType.NIC);
        boolean hasTradeEvidence = documents.stream().anyMatch(document ->
                document.getType() == TechnicianDocumentType.CERTIFICATE
                        || document.getType() == TechnicianDocumentType.WORK_PROOF);

        // The two independent evidence types reduce identity and skill-verification gaps.
        if (!hasNic || !hasTradeEvidence) {
            throw new ConflictException(
                    "Approval requires an NIC document and a certificate or work-proof document"
            );
        }
    }
}
