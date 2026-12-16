package lk.homefix.technician.service;

import lk.homefix.common.exception.ConflictException;
import lk.homefix.technician.domain.TechnicianDocument;
import lk.homefix.technician.domain.TechnicianDocumentType;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.dto.RejectTechnicianRequest;
import lk.homefix.technician.repo.TechnicianDocumentRepository;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies administrator verification decisions and document evidence requirements.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianVerificationServiceTest {

    @Mock
    private TechnicianProfileRepository technicianProfileRepository;

    @Mock
    private TechnicianDocumentRepository technicianDocumentRepository;

    /**
     * Approves a pending profile when NIC and work-proof evidence are present.
     */
    @Test
    @DisplayName("pending technician is approved with NIC and work proof")
    void approvesWithRequiredDocuments() throws Exception {
        UUID technicianId = technicianId();
        TechnicianProfile profile = profile(technicianId, VerificationStatus.PENDING);
        stubProfile(technicianId, profile);
        stubSave(profile);
        when(technicianDocumentRepository.findAllByTechnicianIdOrderByCreatedAtDesc(technicianId))
                .thenReturn(List.of(
                        document(technicianId, TechnicianDocumentType.NIC),
                        document(technicianId, TechnicianDocumentType.WORK_PROOF)
                ));

        var response = service().approve(technicianId);

        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.APPROVED);
        assertThat(response.approvedAt()).isNotNull();
        assertThat(response.rejectionReason()).isNull();
        verify(technicianProfileRepository).save(profile);
    }

    /**
     * Rejects approval when no identity document was uploaded.
     */
    @Test
    @DisplayName("approval requires an NIC document")
    void rejectsApprovalWithoutNic() throws Exception {
        UUID technicianId = technicianId();
        TechnicianProfile profile = profile(technicianId, VerificationStatus.PENDING);
        stubProfile(technicianId, profile);
        when(technicianDocumentRepository.findAllByTechnicianIdOrderByCreatedAtDesc(technicianId))
                .thenReturn(List.of(document(technicianId, TechnicianDocumentType.CERTIFICATE)));

        assertThatThrownBy(() -> service().approve(technicianId))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Approval requires an NIC document and a certificate or work-proof document");
        verify(technicianProfileRepository, never()).save(profile);
    }

    /**
     * Rejects approval when NIC exists but no trade certificate or work proof exists.
     */
    @Test
    @DisplayName("approval requires certificate or work proof")
    void rejectsApprovalWithoutTradeEvidence() throws Exception {
        UUID technicianId = technicianId();
        TechnicianProfile profile = profile(technicianId, VerificationStatus.PENDING);
        stubProfile(technicianId, profile);
        when(technicianDocumentRepository.findAllByTechnicianIdOrderByCreatedAtDesc(technicianId))
                .thenReturn(List.of(document(technicianId, TechnicianDocumentType.NIC)));

        assertThatThrownBy(() -> service().approve(technicianId))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Approval requires an NIC document and a certificate or work-proof document");
        verify(technicianProfileRepository, never()).save(profile);
    }

    /**
     * Stores the trimmed administrator reason when rejecting a pending profile.
     */
    @Test
    @DisplayName("rejection stores the administrator reason")
    void rejectsWithReason() throws Exception {
        UUID technicianId = technicianId();
        TechnicianProfile profile = profile(technicianId, VerificationStatus.PENDING);
        stubProfile(technicianId, profile);
        stubSave(profile);

        var response = service().reject(technicianId, new RejectTechnicianRequest("  Missing proof  "));

        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.REJECTED);
        assertThat(response.rejectionReason()).isEqualTo("Missing proof");
        verify(technicianProfileRepository).save(profile);
    }

    /**
     * Suspends an approved technician and then restores them through the approval transition.
     */
    @Test
    @DisplayName("approved technician can be suspended and restored")
    void suspendsAndRestoresTechnician() throws Exception {
        UUID technicianId = technicianId();
        TechnicianProfile profile = profile(technicianId, VerificationStatus.APPROVED);
        Instant originalApproval = Instant.parse("2026-12-01T10:00:00Z");
        profile.setApprovedAt(originalApproval);
        stubProfile(technicianId, profile);
        stubSave(profile);

        var suspended = service().suspend(technicianId);
        assertThat(suspended.verificationStatus()).isEqualTo(VerificationStatus.SUSPENDED);
        assertThat(suspended.approvedAt()).isEqualTo(originalApproval);

        var restored = service().approve(technicianId);
        assertThat(restored.verificationStatus()).isEqualTo(VerificationStatus.APPROVED);
        assertThat(restored.approvedAt()).isNotEqualTo(originalApproval);
        verify(technicianDocumentRepository, never())
                .findAllByTechnicianIdOrderByCreatedAtDesc(technicianId);
    }

    private TechnicianVerificationService service() {
        return new TechnicianVerificationService(
                technicianProfileRepository,
                technicianDocumentRepository
        );
    }

    private UUID technicianId() {
        return UUID.fromString("d7f61ebf-d2e9-48a9-995f-4f2a48a74984");
    }

    private void stubProfile(UUID technicianId, TechnicianProfile profile) {
        when(technicianProfileRepository.findById(technicianId)).thenReturn(Optional.of(profile));
    }

    private void stubSave(TechnicianProfile profile) {
        when(technicianProfileRepository.save(profile)).thenReturn(profile);
    }

    private TechnicianProfile profile(UUID technicianId, VerificationStatus status) throws Exception {
        TechnicianProfile profile = new TechnicianProfile(
                UUID.fromString("f6fe6f1e-5f0c-4fb7-bbec-f5db1af65d99"),
                "Technician",
                null,
                5
        );
        Field idField = lk.homefix.common.BaseEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(profile, technicianId);
        profile.setVerificationStatus(status);
        return profile;
    }

    private TechnicianDocument document(UUID technicianId, TechnicianDocumentType type) {
        return new TechnicianDocument(technicianId, type, "technician-documents/" + UUID.randomUUID());
    }
}
