package lk.homefix.property.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Validated editable property fields used for create and update operations.
 *
 * @param name customer-provided property label
 * @param addressLine street address or address line
 * @param city city or town name
 * @param district district name
 * @param latitude selected map-pin latitude
 * @param longitude selected map-pin longitude
 * @param propertyType property type label
 * @param notes optional owner notes
 */
public record UpsertPropertyRequest(
        @NotBlank(message = "Property name is required")
        @Size(max = 120, message = "Property name must not exceed 120 characters")
        String name,

        @NotBlank(message = "Address line is required")
        @Size(max = 255, message = "Address line must not exceed 255 characters")
        String addressLine,

        @NotBlank(message = "City is required")
        @Size(max = 100, message = "City must not exceed 100 characters")
        String city,

        @NotBlank(message = "District is required")
        @Size(max = 100, message = "District must not exceed 100 characters")
        String district,

        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0", message = "Latitude must be at least -90")
        @DecimalMax(value = "90.0", message = "Latitude must be at most 90")
        Double latitude,

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0", message = "Longitude must be at least -180")
        @DecimalMax(value = "180.0", message = "Longitude must be at most 180")
        Double longitude,

        @NotBlank(message = "Property type is required")
        @Size(max = 50, message = "Property type must not exceed 50 characters")
        String propertyType,

        @Size(max = 5000, message = "Notes must not exceed 5000 characters")
        String notes
) {
}
