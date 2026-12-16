package lk.homefix.technician.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.TechnicianServiceArea;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import lk.homefix.technician.repo.TechnicianServiceAreaRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies service-area CRUD ownership and profile scoping.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianServiceAreaServiceTest {

    @Mock
    private TechnicianProfileRepository technicianProfileRepository;

    @Mock
    private TechnicianServiceAreaRepository technicianServiceAreaRepository;

    /**
     * Creates an area under the profile found from the authenticated account UUID.
     */
    @Test
    @DisplayName("service-area creation binds the row to the caller's profile")
    void createsAreaForOwnProfile() throws Exception {
        UUID userId = UUID.fromString("8a02adac-8d85-4a20-a45a-86e22cc5636e");
        UUID profileId = UUID.fromString("355deead-97ee-4d68-a0b0-af134eb625d1");
        TechnicianProfile profile = profile(userId, profileId);
        when(technicianProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(technicianServiceAreaRepository.save(any(TechnicianServiceArea.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = new TechnicianServiceAreaService(
                technicianProfileRepository,
                technicianServiceAreaRepository
        ).createOwnArea(userId, new lk.homefix.technician.dto.UpsertTechnicianServiceAreaRequest(
                "  Colombo  ", 6.9271, 79.8612, 25.0
        ));

        assertThat(response.label()).isEqualTo("Colombo");
        assertThat(response.baseLat()).isEqualTo(6.9271);
        assertThat(response.baseLng()).isEqualTo(79.8612);
        assertThat(response.radiusKm()).isEqualTo(25.0);
        verify(technicianServiceAreaRepository).save(org.mockito.ArgumentMatchers.argThat(
                area -> area.getTechnicianId().equals(profileId)
        ));
    }

    /**
     * Treats another technician's area as missing and never mutates it.
     */
    @Test
    @DisplayName("area update cannot access a row owned by another technician")
    void rejectsAreaOwnedByAnotherTechnician() throws Exception {
        UUID userId = UUID.fromString("8a02adac-8d85-4a20-a45a-86e22cc5636e");
        UUID profileId = UUID.fromString("355deead-97ee-4d68-a0b0-af134eb625d1");
        UUID areaId = UUID.fromString("e8463e84-89ac-4946-b54f-1762f79c5d45");
        when(technicianProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(profile(userId, profileId)));
        when(technicianServiceAreaRepository.findByIdAndTechnicianId(areaId, profileId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> new TechnicianServiceAreaService(
                technicianProfileRepository,
                technicianServiceAreaRepository
        ).updateOwnArea(
                userId,
                areaId,
                new lk.homefix.technician.dto.UpsertTechnicianServiceAreaRequest(
                        "Colombo", 6.9, 79.8, 20.0
                )
        )).isInstanceOf(NotFoundException.class)
                .hasMessage("Technician service area was not found");

        verify(technicianServiceAreaRepository, never()).save(any(TechnicianServiceArea.class));
    }

    /**
     * Updates an area after finding it through the authenticated technician's profile.
     */
    @Test
    @DisplayName("owned service area can be updated")
    void updatesOwnedArea() throws Exception {
        UUID userId = UUID.fromString("8a02adac-8d85-4a20-a45a-86e22cc5636e");
        UUID profileId = UUID.fromString("355deead-97ee-4d68-a0b0-af134eb625d1");
        UUID areaId = UUID.fromString("e8463e84-89ac-4946-b54f-1762f79c5d45");
        TechnicianProfile profile = profile(userId, profileId);
        TechnicianServiceArea area = new TechnicianServiceArea(profileId, "Old area", 6.9, 79.8, 10.0);
        setId(area, areaId);
        when(technicianProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(technicianServiceAreaRepository.findByIdAndTechnicianId(areaId, profileId))
                .thenReturn(Optional.of(area));
        when(technicianServiceAreaRepository.save(area)).thenReturn(area);

        var response = new TechnicianServiceAreaService(
                technicianProfileRepository,
                technicianServiceAreaRepository
        ).updateOwnArea(userId, areaId,
                new lk.homefix.technician.dto.UpsertTechnicianServiceAreaRequest(
                        "Colombo", 6.9271, 79.8612, 25.0
                ));

        assertThat(response.label()).isEqualTo("Colombo");
        assertThat(response.baseLat()).isEqualTo(6.9271);
        assertThat(response.radiusKm()).isEqualTo(25.0);
        verify(technicianServiceAreaRepository).save(area);
    }

    /**
     * Deletes an area only after it is found under the caller's technician profile.
     */
    @Test
    @DisplayName("owned service area can be deleted")
    void deletesOwnedArea() throws Exception {
        UUID userId = UUID.fromString("8a02adac-8d85-4a20-a45a-86e22cc5636e");
        UUID profileId = UUID.fromString("355deead-97ee-4d68-a0b0-af134eb625d1");
        UUID areaId = UUID.fromString("e8463e84-89ac-4946-b54f-1762f79c5d45");
        TechnicianServiceArea area = new TechnicianServiceArea(profileId, "Colombo", 6.9, 79.8, 10.0);
        when(technicianProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(profile(userId, profileId)));
        when(technicianServiceAreaRepository.findByIdAndTechnicianId(areaId, profileId))
                .thenReturn(Optional.of(area));

        new TechnicianServiceAreaService(
                technicianProfileRepository,
                technicianServiceAreaRepository
        ).deleteOwnArea(userId, areaId);

        verify(technicianServiceAreaRepository).delete(area);
    }

    private TechnicianProfile profile(UUID userId, UUID profileId) throws Exception {
        TechnicianProfile profile = new TechnicianProfile(userId, "Technician", null, 2);
        Field idField = lk.homefix.common.BaseEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(profile, profileId);
        return profile;
    }

    private void setId(TechnicianServiceArea area, UUID id) throws Exception {
        Field idField = lk.homefix.common.BaseEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(area, id);
    }
}
