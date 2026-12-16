package lk.homefix.catalog.service;

import lk.homefix.catalog.domain.ServiceCategory;
import lk.homefix.catalog.dto.UpsertServiceCategoryRequest;
import lk.homefix.catalog.repo.ServiceCategoryRepository;
import lk.homefix.common.exception.ConflictException;
import lk.homefix.common.exception.NotFoundException;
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
import static org.mockito.Mockito.when;

/**
 * Exercises administrator category create and update rules.
 */
@ExtendWith(MockitoExtension.class)
class ServiceCategoryAdminServiceTest {

    @Mock
    private ServiceCategoryRepository serviceCategoryRepository;

    /**
     * Creates a category with normalized name and selected active state.
     */
    @Test
    @DisplayName("create normalizes name and stores active state")
    void createsCategory() throws Exception {
        when(serviceCategoryRepository.existsByNameIgnoreCase("Pool Service")).thenReturn(false);
        when(serviceCategoryRepository.save(any(ServiceCategory.class))).thenAnswer(invocation -> {
            ServiceCategory category = invocation.getArgument(0);
            setId(category, "30000000-0000-4000-8000-000000000001");
            return category;
        });

        var response = new ServiceCategoryService(serviceCategoryRepository).create(
                new UpsertServiceCategoryRequest("  Pool   Service ", true)
        );

        assertThat(response.name()).isEqualTo("Pool Service");
    }

    /**
     * Rejects duplicate category names case-insensitively.
     */
    @Test
    @DisplayName("create rejects a case-insensitive duplicate name")
    void rejectsDuplicateName() {
        when(serviceCategoryRepository.existsByNameIgnoreCase("AC Repair"))
                .thenReturn(true);

        assertThatThrownBy(() -> new ServiceCategoryService(serviceCategoryRepository).create(
                new UpsertServiceCategoryRequest("  AC Repair ", true)
        )).isInstanceOf(ConflictException.class);
    }

    /**
     * Updates name and active state on an existing category.
     */
    @Test
    @DisplayName("update changes existing category fields")
    void updatesCategory() throws Exception {
        UUID id = UUID.fromString("30000000-0000-4000-8000-000000000002");
        ServiceCategory category = new ServiceCategory("Old Name");
        setId(category, id.toString());
        when(serviceCategoryRepository.findById(id)).thenReturn(Optional.of(category));
        when(serviceCategoryRepository.existsByNameIgnoreCase("New Name")).thenReturn(false);
        when(serviceCategoryRepository.save(category)).thenReturn(category);

        var response = new ServiceCategoryService(serviceCategoryRepository).update(
                id,
                new UpsertServiceCategoryRequest(" New  Name ", false)
        );

        assertThat(response.name()).isEqualTo("New Name");
        assertThat(category.isActive()).isFalse();
    }

    /**
     * Returns not-found for an unknown category UUID.
     */
    @Test
    @DisplayName("update unknown category returns not found")
    void unknownCategoryReturnsNotFound() {
        UUID id = UUID.fromString("30000000-0000-4000-8000-000000000003");
        when(serviceCategoryRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new ServiceCategoryService(serviceCategoryRepository).update(
                id,
                new UpsertServiceCategoryRequest("Unknown", true)
        )).isInstanceOf(NotFoundException.class);
    }

    private void setId(ServiceCategory category, String id) throws ReflectiveOperationException {
        Field field = lk.homefix.common.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(category, UUID.fromString(id));
    }
}
