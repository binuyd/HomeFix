package lk.homefix.catalog.dto;

import lk.homefix.catalog.domain.ServiceCategory;

import java.util.UUID;

/**
 * Safe public representation of an active service category.
 *
 * @param id category UUID
 * @param name category display name
 */
public record ServiceCategoryResponse(UUID id, String name) {

    /**
     * Maps a persisted category to its public-safe response.
     *
     * @param category persisted service category
     * @return API category representation
     */
    public static ServiceCategoryResponse from(ServiceCategory category) {
        return new ServiceCategoryResponse(category.getId(), category.getName());
    }
}
