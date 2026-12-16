package lk.homefix.technician.service;

import lk.homefix.storage.service.StorageService;
import lk.homefix.storage.service.UploadCategory;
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
import org.springframework.mock.web.MockMultipartFile;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies private technician-document upload and metadata persistence behavior.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianDocumentServiceTest {

    @Mock
    private TechnicianProfileRepository technicianProfileRepository;

    @Mock
    private TechnicianDocumentRepository technicianDocumentRepository;

    @Mock
    private StorageService storageService;

    /**
     * Stores bytes and persists the returned key while returning only safe metadata.
     */
    @Test
    @DisplayName("document upload stores a pending metadata row without exposing its key")
    void uploadsDocumentAndReturnsSafeMetadata() throws Exception {
        UUID userId = UUID.fromString("4a9fc9e8-1ef7-4f69-8798-f2ed03cd7ecf");
        UUID profileId = UUID.fromString("d88f4492-0e55-41e1-befa-62d7de8ee0d1");
        when(technicianProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(profile(userId, profileId)));
        when(storageService.upload(
                eq("technician-documents"),
                eq(UploadCategory.DOCUMENT),
                any(),
                anyLong(),
                anyString()
        )).thenReturn("technician-documents/9b6725fa-7c8b-4d49-80d6-2ac63b7c51a6");
        when(technicianDocumentRepository.saveAndFlush(any(TechnicianDocument.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        MockMultipartFile file = new MockMultipartFile(
                "file", "identity.pdf", "application/pdf", new byte[] {1, 2, 3}
        );

        var response = service().uploadOwnDocument(userId, TechnicianDocumentType.NIC, file);

        assertThat(response.type()).isEqualTo(TechnicianDocumentType.NIC);
        assertThat(response.status()).isEqualTo(TechnicianDocumentStatus.PENDING);
        verify(storageService).upload(
                eq("technician-documents"),
                eq(UploadCategory.DOCUMENT),
                any(),
                eq(3L),
                eq("application/pdf")
        );
        verify(technicianDocumentRepository).saveAndFlush(org.mockito.ArgumentMatchers.argThat(document ->
                document.getTechnicianId().equals(profileId)
                        && document.getStorageKey().startsWith("technician-documents/")
        ));
    }

    /**
     * Removes the uploaded object when document metadata cannot be committed.
     */
    @Test
    @DisplayName("metadata persistence failure compensates by deleting the uploaded object")
    void deletesUploadedObjectWhenMetadataSaveFails() throws Exception {
        UUID userId = UUID.fromString("4a9fc9e8-1ef7-4f69-8798-f2ed03cd7ecf");
        when(technicianProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(profile(userId,
                        UUID.fromString("d88f4492-0e55-41e1-befa-62d7de8ee0d1"))));
        String storageKey = "technician-documents/9b6725fa-7c8b-4d49-80d6-2ac63b7c51a6";
        when(storageService.upload(eq("technician-documents"), eq(UploadCategory.DOCUMENT),
                any(), anyLong(), anyString())).thenReturn(storageKey);
        when(technicianDocumentRepository.saveAndFlush(any(TechnicianDocument.class)))
                .thenThrow(new IllegalStateException("database unavailable"));
        MockMultipartFile file = new MockMultipartFile(
                "file", "identity.png", "image/png", new byte[] {4, 5, 6}
        );

        assertThatThrownBy(() -> service().uploadOwnDocument(userId, TechnicianDocumentType.NIC, file))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("database unavailable");

        verify(storageService).delete(storageKey);
    }

    /**
     * Does not upload content when the caller has no technician profile.
     */
    @Test
    @DisplayName("missing technician profile prevents document upload")
    void requiresExistingProfile() throws Exception {
        UUID userId = UUID.fromString("4a9fc9e8-1ef7-4f69-8798-f2ed03cd7ecf");
        when(technicianProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());
        MockMultipartFile file = new MockMultipartFile(
                "file", "identity.png", "image/png", new byte[] {4, 5, 6}
        );

        assertThatThrownBy(() -> service().uploadOwnDocument(userId, TechnicianDocumentType.NIC, file))
                .isInstanceOf(lk.homefix.common.exception.NotFoundException.class);

        verify(storageService, never()).upload(anyString(), any(), any(), anyLong(), anyString());
    }

    private TechnicianDocumentService service() {
        return new TechnicianDocumentService(
                technicianProfileRepository,
                technicianDocumentRepository,
                storageService
        );
    }

    private TechnicianProfile profile(UUID userId, UUID profileId) throws Exception {
        TechnicianProfile profile = new TechnicianProfile(userId, "Technician", null, 2);
        Field idField = lk.homefix.common.BaseEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(profile, profileId);
        return profile;
    }
}
