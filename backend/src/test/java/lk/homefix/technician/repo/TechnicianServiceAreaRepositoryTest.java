package lk.homefix.technician.repo;

import jakarta.persistence.EntityManager;
import lk.homefix.catalog.domain.ServiceCategory;
import lk.homefix.technician.domain.TechnicianCategory;
import lk.homefix.technician.domain.TechnicianProfile;
import lk.homefix.technician.domain.TechnicianServiceArea;
import lk.homefix.technician.domain.VerificationStatus;
import lk.homefix.technician.repo.TechnicianServiceAreaRepository.BoundingBox;
import lk.homefix.user.domain.Role;
import lk.homefix.user.domain.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies bounding-box pre-filtering of technician service areas in the technician repository layer.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TechnicianServiceAreaRepositoryTest {

    private static final double COLOMBO_LAT = 6.9271;
    private static final double COLOMBO_LNG = 79.8612;

    @Autowired
    private TechnicianServiceAreaRepository technicianServiceAreaRepository;

    @Autowired
    private EntityManager entityManager;

    /**
     * Verifies that only approved technicians offering the category inside the bounding box are returned,
     * including a technician's second eligible service area while excluding outside/unapproved/wrong-category rows.
     */
    @Test
    @DisplayName("bounding-box query returns only approved category-matching service areas inside the box")
    void findsOnlyApprovedCategoryMatchingAreasInBoundingBox() {
        ServiceCategory plumbing = persistCategory("BoundingBox Plumbing");
        ServiceCategory electrical = persistCategory("BoundingBox Electrical");

        // Approved technician with two areas: one in Colombo (in box), one in Kandy (outside 20 km box).
        TechnicianProfile approvedMultiArea = persistTechnician(
                "tech.approved@example.test",
                "Approved Multi Area",
                VerificationStatus.APPROVED
        );
        persistTechnicianCategory(approvedMultiArea.getId(), plumbing.getId());
        TechnicianServiceArea colomboArea = persistArea(
                approvedMultiArea.getId(),
                "Colombo",
                6.9271,
                79.8612,
                15.0
        );
        persistArea(
                approvedMultiArea.getId(),
                "Kandy",
                7.2906,
                80.6337,
                15.0
        );

        // Approved technician whose first area is far away, but second area (Dehiwala) is inside the box.
        TechnicianProfile approvedSecondArea = persistTechnician(
                "tech.second@example.test",
                "Approved Second Area",
                VerificationStatus.APPROVED
        );
        persistTechnicianCategory(approvedSecondArea.getId(), plumbing.getId());
        persistArea(
                approvedSecondArea.getId(),
                "Galle",
                6.0535,
                80.2210,
                10.0
        );
        TechnicianServiceArea dehiwalaArea = persistArea(
                approvedSecondArea.getId(),
                "Dehiwala",
                6.8511,
                79.8659,
                10.0
        );

        // Pending technician inside the box and offering plumbing -> must be excluded.
        TechnicianProfile pendingTech = persistTechnician(
                "tech.pending@example.test",
                "Pending Tech",
                VerificationStatus.PENDING
        );
        persistTechnicianCategory(pendingTech.getId(), plumbing.getId());
        persistArea(pendingTech.getId(), "Nugegoda", 6.8649, 79.8997, 10.0);

        // Approved technician inside the box, but offering only electrical -> must be excluded.
        TechnicianProfile wrongCategoryTech = persistTechnician(
                "tech.electrical@example.test",
                "Wrong Category Tech",
                VerificationStatus.APPROVED
        );
        persistTechnicianCategory(wrongCategoryTech.getId(), electrical.getId());
        persistArea(wrongCategoryTech.getId(), "Bambalapitiya", 6.8935, 79.8555, 10.0);

        entityManager.flush();

        List<TechnicianServiceArea> candidates = technicianServiceAreaRepository.findCandidatesInBoundingBox(
                VerificationStatus.APPROVED,
                plumbing.getId(),
                COLOMBO_LAT,
                COLOMBO_LNG,
                20.0,
                Pageable.unpaged()
        );

        assertThat(candidates)
                .extracting(TechnicianServiceArea::getId)
                .containsExactlyInAnyOrder(colomboArea.getId(), dehiwalaArea.getId());
    }

    /**
     * Verifies that the Pageable parameter caps the number of candidate areas returned.
     */
    @Test
    @DisplayName("bounding-box query respects pageable candidate cap")
    void capsReturnedCandidatesUsingPageable() {
        ServiceCategory plumbing = persistCategory("BoundingBox Cap Plumbing");
        TechnicianProfile tech = persistTechnician(
                "tech.cap@example.test",
                "Capped Tech",
                VerificationStatus.APPROVED
        );
        persistTechnicianCategory(tech.getId(), plumbing.getId());
        persistArea(tech.getId(), "Area A", 6.9271, 79.8612, 10.0);
        persistArea(tech.getId(), "Area B", 6.9300, 79.8650, 10.0);
        entityManager.flush();

        List<TechnicianServiceArea> candidates = technicianServiceAreaRepository.findCandidatesInBoundingBox(
                VerificationStatus.APPROVED,
                plumbing.getId(),
                COLOMBO_LAT,
                COLOMBO_LNG,
                20.0,
                PageRequest.of(0, 1)
        );

        assertThat(candidates).hasSize(1);
    }

    /**
     * Verifies that BoundingBox.around rejects non-positive radii and produces symmetric bounds at the equator.
     */
    @Test
    @DisplayName("BoundingBox.around computes expected bounds and rejects invalid radius")
    void computesBoundingBoxAndValidatesRadius() {
        BoundingBox box = BoundingBox.around(0.0, 80.0, 111.195);

        assertThat(box.minLat()).isBetween(-1.05, -0.95);
        assertThat(box.maxLat()).isBetween(0.95, 1.05);
        assertThat(box.minLng()).isBetween(78.95, 79.05);
        assertThat(box.maxLng()).isBetween(80.95, 81.05);

        assertThatThrownBy(() -> BoundingBox.around(COLOMBO_LAT, COLOMBO_LNG, 0.0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private ServiceCategory persistCategory(String name) {
        ServiceCategory category = new ServiceCategory(name);
        entityManager.persist(category);
        return category;
    }

    private TechnicianProfile persistTechnician(String email, String displayName, VerificationStatus status) {
        User user = new User(
                email,
                "$2a$10$test-hash-value-not-used",
                displayName,
                "+94770000000",
                Role.TECHNICIAN
        );
        entityManager.persist(user);
        TechnicianProfile profile = new TechnicianProfile(user.getId(), displayName, null, 3);
        profile.setVerificationStatus(status);
        entityManager.persist(profile);
        return profile;
    }

    private void persistTechnicianCategory(UUID technicianId, UUID categoryId) {
        entityManager.persist(new TechnicianCategory(technicianId, categoryId));
    }

    private TechnicianServiceArea persistArea(
            UUID technicianId,
            String label,
            double lat,
            double lng,
            double radiusKm
    ) {
        TechnicianServiceArea area = new TechnicianServiceArea(technicianId, label, lat, lng, radiusKm);
        entityManager.persist(area);
        return area;
    }
}
