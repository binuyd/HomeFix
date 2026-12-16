package lk.homefix.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request for creating or updating a service category.
 *
 * @param name unique category display name
 * @param active whether the category is available for new work
 */
public record UpsertServiceCategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(min = 2, max = 100, message = "Category name must be between 2 and 100 characters")
        String name,

        Boolean active
) {
}
