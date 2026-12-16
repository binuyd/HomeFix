package lk.homefix.technician.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.storage.service.StorageService;
import lk.homefix.technician.domain.TechnicianDocument;
import lk.homefix.technician.domain.TechnicianDocumentStatus;
import lk.homefix.technician.domain.TechnicianDocumentType;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.repo.TechnicianDocumentRepository;
import lk.homefix.technician.repo.TechnicianProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.lang.reflect.Field;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies administrator-only technician-document URL generation.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianDocumentAdminServiceTest {

    @Mock
    private TechnicianProfileRepository technicianProfileRepository;

    @Mock
    private TechnicianDocumentRepository technicianDocumentRepository;

    @Mock
    private StorageService storageService;

    /**
     * Returns private document metadata with a ten-minute presigned URL.
     */
    @Test
    @DisplayName("existing technician documents receive short-lived URLs")
    void returnsDocumentsWithShortLivedUrls() throws Exception {
        UUID technicianId = UUID.fromString("f1cb78aa-eafe-42f3-9203-2eb594b26e13");
        TechnicianDocument document = document(technicianId);
        URI url = URI.create("https://storage.example.test/presigned/secret");
        when(technicianProfileRepository.findById(technicianId))
                .thenReturn(Optional.of(profile(technicianId)));
        when(technicianDocumentRepository.findAllByTechnicianIdOrderByCreatedAtDesc(technicianId))
                .thenReturn(List.of(document));
        when(storageService.getUrl(
                "technician-documents/private-object",
                Duration.ofMinutes(10)
        )).thenReturn(url);
        Instant before = Instant.now();

        var responses = new TechnicianDocumentAdminService(
                technicianProfileRepository,
                technicianDocumentRepository,
                storageService
        ).listDocuments(technicianId);

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().downloadUrl()).isEqualTo(url);
        assertThat(responses.getFirst().type()).isEqualTo(TechnicianDocumentType.NIC);
        assertThat(responses.getFirst().status()).isEqualTo(TechnicianDocumentStatus.PENDING);
        assertThat(responses.getFirst().urlExpiresAt())
                .isBetween(before.plus(Duration.ofMinutes(10)), Instant.now().plus(Duration.ofMinutes(10)));
        verify(storageService).getUrl("technician-documents/private-object", Duration.ofMinutes(10));
    }

    /**
     * Rejects unknown profile IDs before querying or signing any document keys.
     */
    @Test
    @DisplayName("unknown technician profile has no documents")
    void rejectsUnknownTechnician() {
        UUID technicianId = UUID.fromString("f1cb78aa-eafe-42f3-9203-2eb594b26e13");
        when(technicianProfileRepository.findById(technicianId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new TechnicianDocumentAdminService(
                technicianProfileRepository,
                technicianDocumentRepository,
                storageService
        ).listDocuments(technicianId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Technician profile was not found");

        verify(technicianDocumentRepository, never())
                .findAllByTechnicianIdOrderByCreatedAtDesc(technicianId);
    }

    private TechnicianProfile profile(UUID technicianId) throws Exception {
        TechnicianProfile profile = new TechnicianProfile(
                UUID.fromString("f6fe6f1e-5f0c-4fb7-bbec-f5db1af65d99"),
                "Technician",
                null,
                5
        );
        setId(profile, technicianId);
        return profile;
    }

    private TechnicianDocument document(UUID technicianId) throws Exception {
        TechnicianDocument document = new TechnicianDocument(
                technicianId,
                TechnicianDocumentType.NIC,
                "technician-documents/private-object"
        );
        setId(document, UUID.fromString("de4ddff9-dc5c-4b89-978e-3b3a6e0e2990"));
        return document;
    }

    private void setId(lk.homefix.common.BaseEntity entity, UUID id) throws Exception {
        Field idField = lk.homefix.common.BaseEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(entity, id);
    }
}
