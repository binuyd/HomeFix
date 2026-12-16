package lk.homefix.technician.service;

import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.dto.UpsertTechnicianProfileRequest;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies technician profile create and update rules.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianProfileServiceTest {

    @Mock
    private TechnicianProfileRepository technicianProfileRepository;

    /**
     * Creates a new technician profile with pending verification and normalized fields.
     */
    @Test
    @DisplayName("first profile save creates a pending profile")
    void createsPendingProfile() {
        UUID userId = UUID.fromString("d31eab10-4a8e-41f3-9b5d-97ddc1763f53");
        when(technicianProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(technicianProfileRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = new TechnicianProfileService(technicianProfileRepository).saveOwnProfile(
                userId,
                new UpsertTechnicianProfileRequest("  Nimal Repairs  ", "  AC specialist  ", 8)
        );

        assertThat(response.displayName()).isEqualTo("Nimal Repairs");
        assertThat(response.bio()).isEqualTo("AC specialist");
        assertThat(response.experienceYears()).isEqualTo(8);
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
        verify(technicianProfileRepository).save(org.mockito.ArgumentMatchers.any(TechnicianProfile.class));
    }

    /**
     * Updates profile fields without resetting prior administrator approval data.
     */
    @Test
    @DisplayName("profile edit preserves verification state and approval timestamp")
    void updatesProfileWithoutResettingVerification() {
        UUID userId = UUID.fromString("c2674118-374f-428e-b7d0-4e7b93167181");
        TechnicianProfile profile = new TechnicianProfile(userId, "Old Name", "Old bio", 3);
        profile.setVerificationStatus(VerificationStatus.APPROVED);
        var approvedAt = java.time.Instant.parse("2026-12-01T10:00:00Z");
        profile.setApprovedAt(approvedAt);
        when(technicianProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(technicianProfileRepository.save(profile)).thenReturn(profile);

        var response = new TechnicianProfileService(technicianProfileRepository).saveOwnProfile(
                userId,
                new UpsertTechnicianProfileRequest("Updated Name", "   ", 5)
        );

        assertThat(response.displayName()).isEqualTo("Updated Name");
        assertThat(response.bio()).isNull();
        assertThat(response.experienceYears()).isEqualTo(5);
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.APPROVED);
        assertThat(response.approvedAt()).isEqualTo(approvedAt);
    }
}
