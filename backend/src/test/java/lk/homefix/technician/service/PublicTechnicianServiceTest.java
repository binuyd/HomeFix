package lk.homefix.technician.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies public technician visibility and response redaction.
 */
@ExtendWith(MockitoExtension.class)
class PublicTechnicianServiceTest {

    @Mock
    private TechnicianProfileRepository technicianProfileRepository;

    /**
     * Returns safe profile fields for an approved technician.
     */
    @Test
    @DisplayName("approved technician returns public-safe profile data")
    void returnsApprovedProfile() throws Exception {
        UUID technicianId = technicianId();
        TechnicianProfile profile = profile(technicianId, VerificationStatus.APPROVED);
        when(technicianProfileRepository.findByIdAndVerificationStatus(
                technicianId,
                VerificationStatus.APPROVED
        )).thenReturn(Optional.of(profile));

        var response = new PublicTechnicianService(technicianProfileRepository)
                .getApprovedProfile(technicianId);

        assertThat(response.id()).isEqualTo(technicianId);
        assertThat(response.displayName()).isEqualTo("Nimal Repairs");
        assertThat(response.verified()).isTrue();
        verify(technicianProfileRepository)
                .findByIdAndVerificationStatus(technicianId, VerificationStatus.APPROVED);
    }

    /**
     * Hides pending profiles behind the same not-found response as an unknown UUID.
     */
    @Test
    @DisplayName("non-approved technician profile is not publicly visible")
    void hidesNonApprovedProfile() {
        UUID technicianId = technicianId();
        when(technicianProfileRepository.findByIdAndVerificationStatus(
                technicianId,
                VerificationStatus.APPROVED
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new PublicTechnicianService(technicianProfileRepository)
                .getApprovedProfile(technicianId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Technician profile was not found");
    }

    private UUID technicianId() {
        return UUID.fromString("314cb441-cf20-42c9-af1e-2541cbc92789");
    }

    private TechnicianProfile profile(UUID id, VerificationStatus status) throws Exception {
        TechnicianProfile profile = new TechnicianProfile(
                UUID.fromString("f6fe6f1e-5f0c-4fb7-bbec-f5db1af65d99"),
                "Nimal Repairs",
                "AC specialist",
                8
        );
        Field idField = lk.homefix.common.BaseEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(profile, id);
        profile.setVerificationStatus(status);
        return profile;
    }
}
