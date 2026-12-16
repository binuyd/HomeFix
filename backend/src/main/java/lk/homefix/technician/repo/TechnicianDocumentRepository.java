package lk.homefix.technician.repo;

import lk.homefix.technician.domain.TechnicianDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

/**
 * Persistence operations for private technician verification-document metadata.
 */
public interface TechnicianDocumentRepository extends JpaRepository<TechnicianDocument, UUID> {

    /**
     * Lists a technician's verification documents newest first for admin review.
     *
     * @param technicianId technician profile UUID
     * @return document metadata rows for the profile
     */
    List<TechnicianDocument> findAllByTechnicianIdOrderByCreatedAtDesc(UUID technicianId);
}
