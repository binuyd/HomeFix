package lk.homefix.catalog.repo;

import lk.homefix.catalog.domain.ServiceCategory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies service-category persistence and active-state mapping.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ServiceCategoryRepositoryTest {

    @Autowired
    private ServiceCategoryRepository serviceCategoryRepository;

    /**
     * Persists an active category and finds it by unique name.
     */
    @Test
    @DisplayName("active category is persisted and found by name")
    void savesAndFindsCategoryByName() {
        ServiceCategory category = new ServiceCategory("Repository Test Plumbing");

        serviceCategoryRepository.saveAndFlush(category);

        assertThat(serviceCategoryRepository.findByName("Repository Test Plumbing"))
                .isPresent()
                .get()
                .extracting(ServiceCategory::getName, ServiceCategory::isActive)
                .containsExactly("Repository Test Plumbing", true);
        assertThat(serviceCategoryRepository.existsByName("Repository Test Plumbing")).isTrue();
    }

    /**
     * Persists an inactive category while retaining it for historical records.
     */
    @Test
    @DisplayName("inactive category remains persisted")
    void savesInactiveCategory() {
        ServiceCategory category = new ServiceCategory("Removed Category");
        category.setActive(false);

        serviceCategoryRepository.saveAndFlush(category);

        assertThat(serviceCategoryRepository.findByName("Removed Category"))
                .isPresent()
                .get()
                .extracting(ServiceCategory::isActive)
                .isEqualTo(false);
    }

    /**
     * Unknown category names do not match existing records.
     */
    @Test
    @DisplayName("unknown category name is not found")
    void unknownCategoryReturnsEmpty() {
        assertThat(serviceCategoryRepository.findByName("Not A Category")).isEmpty();
        assertThat(serviceCategoryRepository.existsByName("Not A Category")).isFalse();
    }

    /**
     * Verifies the base catalog migration creates active categories for common home services.
     */
    @Test
    @DisplayName("base service categories are seeded and active")
    void findsSeededBaseCategories() {
        assertThat(serviceCategoryRepository.findByName("Plumbing"))
                .isPresent()
                .get()
                .extracting(ServiceCategory::isActive)
                .isEqualTo(true);
        assertThat(serviceCategoryRepository.findByName("Electrical"))
                .isPresent()
                .get()
                .extracting(ServiceCategory::isActive)
                .isEqualTo(true);
        assertThat(serviceCategoryRepository.findByName("AC Repair"))
                .isPresent()
                .get()
                .extracting(ServiceCategory::isActive)
                .isEqualTo(true);
        assertThat(serviceCategoryRepository.findByName("Appliance Repair")).isPresent();
        assertThat(serviceCategoryRepository.findByName("Carpentry")).isPresent();
        assertThat(serviceCategoryRepository.findByName("Painting")).isPresent();
        assertThat(serviceCategoryRepository.findByName("Cleaning")).isPresent();
    }

    /**
     * Verifies repository filtering excludes an inactive category and sorts active names.
     */
    @Test
    @DisplayName("active category query excludes inactive rows and sorts by name")
    void listsOnlyActiveCategoriesInNameOrder() {
        ServiceCategory zCategory = new ServiceCategory("Zed Test Category");
        ServiceCategory inactive = new ServiceCategory("Inactive Test Category");
        inactive.setActive(false);
        serviceCategoryRepository.saveAndFlush(zCategory);
        serviceCategoryRepository.saveAndFlush(inactive);

        var categories = serviceCategoryRepository.findByActiveTrueOrderByNameAsc();

        assertThat(categories)
                .extracting(ServiceCategory::getName)
                .doesNotContain("Inactive Test Category");
        assertThat(categories)
                .extracting(ServiceCategory::getName)
                .isSorted();
    }

    /**
     * Verifies case-insensitive duplicate name detection in the repository.
     */
    @Test
    @DisplayName("category name duplicate query ignores letter case")
    void detectsCaseInsensitiveDuplicateName() {
        ServiceCategory category = new ServiceCategory("Case Test Category");
        serviceCategoryRepository.saveAndFlush(category);

        assertThat(serviceCategoryRepository.existsByNameIgnoreCase("case test category")).isTrue();
        assertThat(serviceCategoryRepository.existsByNameIgnoreCase("CASE TEST CATEGORY")).isTrue();
    }
}
