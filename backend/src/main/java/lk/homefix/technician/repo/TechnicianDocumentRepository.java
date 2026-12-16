package lk.homefix.technician.repo;

import lk.homefix.technician.domain.TechnicianDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

/**
 * Persistence operations for private technician verification-document metadata.
 */
public interface TechnicianDocumentRepository extends JpaRepository<TechnicianDocument, UUID> {
}
