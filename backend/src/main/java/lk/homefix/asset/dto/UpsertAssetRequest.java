package lk.homefix.asset.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Validated asset fields used when registering an asset under a property.
 *
 * @param name customer-provided asset label
 * @param category type of household asset
 * @param brand manufacturer, when known
 * @param model model name or number, when known
 * @param installDate installation date, when known
 * @param warrantyExpiryDate warranty expiry date, or null when unknown or not applicable
 * @param notes optional owner notes
 */
public record UpsertAssetRequest(
        @NotBlank(message = "Asset name is required")
        @Size(max = 120, message = "Asset name must not exceed 120 characters")
        String name,

        @NotBlank(message = "Asset category is required")
        @Size(max = 100, message = "Asset category must not exceed 100 characters")
        String category,

        @Size(max = 120, message = "Brand must not exceed 120 characters")
        String brand,

        @Size(max = 120, message = "Model must not exceed 120 characters")
        String model,

        LocalDate installDate,

        LocalDate warrantyExpiryDate,

        @Size(max = 5000, message = "Notes must not exceed 5000 characters")
        String notes
) {
}
