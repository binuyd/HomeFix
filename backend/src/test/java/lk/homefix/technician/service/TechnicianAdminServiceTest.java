package lk.homefix.technician.service;

import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies administrator technician-list filtering and response mapping.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianAdminServiceTest {

    @Mock
    private TechnicianProfileRepository technicianProfileRepository;

    /**
     * Filters by verification status and maps only safe profile fields.
     */
    @Test
    @DisplayName("status filter returns matching admin technician summaries")
    void filtersTechniciansByStatus() throws Exception {
        UUID profileId = UUID.fromString("d4c5fe2f-d2a4-4458-9e9b-a7085179c949");
        TechnicianProfile pending = profile(profileId);
        when(technicianProfileRepository.findByVerificationStatusOrderByCreatedAtDesc(
                VerificationStatus.PENDING
        )).thenReturn(List.of(pending));

        var results = new TechnicianAdminService(technicianProfileRepository)
                .listTechnicians(VerificationStatus.PENDING);

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().id()).isEqualTo(profileId);
        assertThat(results.getFirst().verificationStatus()).isEqualTo(VerificationStatus.PENDING);
        verify(technicianProfileRepository)
                .findByVerificationStatusOrderByCreatedAtDesc(VerificationStatus.PENDING);
    }

    /**
     * Omits the filter query when the administrator requests all profiles.
     */
    @Test
    @DisplayName("missing status filter returns all profiles newest first")
    void listsAllTechnicians() {
        when(technicianProfileRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());

        assertThat(new TechnicianAdminService(technicianProfileRepository)
                .listTechnicians(null)).isEmpty();
        verify(technicianProfileRepository).findAllByOrderByCreatedAtDesc();
    }

    private TechnicianProfile profile(UUID profileId) throws Exception {
        TechnicianProfile profile = new TechnicianProfile(
                UUID.fromString("d7996b36-1a2e-45d2-a4cf-d6c424099181"),
                "Nimal Repairs",
                "AC specialist",
                8
        );
        Field idField = lk.homefix.common.BaseEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(profile, profileId);
        return profile;
    }
}
