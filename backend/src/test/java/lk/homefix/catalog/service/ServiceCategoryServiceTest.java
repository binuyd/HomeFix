package lk.homefix.catalog.service;

import lk.homefix.catalog.domain.ServiceCategory;
import lk.homefix.catalog.repo.ServiceCategoryRepository;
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
 * Verifies active-category filtering is delegated to the repository.
 */
@ExtendWith(MockitoExtension.class)
class ServiceCategoryServiceTest {

    @Mock
    private ServiceCategoryRepository serviceCategoryRepository;

    /**
     * Maps repository results to safe category DTOs without inactive entities.
     */
    @Test
    @DisplayName("active categories are returned as public-safe DTOs")
    void listsActiveCategories() throws Exception {
        ServiceCategory plumbing = activeCategory("Plumbing", "20000000-0000-4000-8000-000000000001");
        ServiceCategory electrical = activeCategory("Electrical", "20000000-0000-4000-8000-000000000002");
        when(serviceCategoryRepository.findByActiveTrueOrderByNameAsc())
                .thenReturn(List.of(electrical, plumbing));

        var categories = new ServiceCategoryService(serviceCategoryRepository).listActive();

        assertThat(categories)
                .extracting(category -> category.name())
                .containsExactly("Electrical", "Plumbing");
        verify(serviceCategoryRepository).findByActiveTrueOrderByNameAsc();
    }

    /**
     * Returns an empty list when no active categories exist.
     */
    @Test
    @DisplayName("empty active catalog returns an empty list")
    void returnsEmptyActiveCatalog() {
        when(serviceCategoryRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of());

        assertThat(new ServiceCategoryService(serviceCategoryRepository).listActive()).isEmpty();
    }

    private ServiceCategory activeCategory(String name, String id) throws ReflectiveOperationException {
        ServiceCategory category = new ServiceCategory(name);
        Field field = lk.homefix.common.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(category, UUID.fromString(id));
        return category;
    }
}
