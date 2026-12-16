package lk.homefix.technician.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Editable fields for one service area owned by the authenticated technician.
 *
 * @param label human-readable location label
 * @param baseLat declared area-center latitude
 * @param baseLng declared area-center longitude
 * @param radiusKm declared coverage radius in kilometers
 */
public record UpsertTechnicianServiceAreaRequest(
        @NotBlank(message = "Service-area label is required")
        @Size(max = 100, message = "Service-area label must not exceed 100 characters")
        String label,

        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0", message = "Latitude must be at least -90")
        @DecimalMax(value = "90.0", message = "Latitude must be at most 90")
        Double baseLat,

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0", message = "Longitude must be at least -180")
        @DecimalMax(value = "180.0", message = "Longitude must be at most 180")
        Double baseLng,

        @NotNull(message = "Radius is required")
        @Positive(message = "Radius must be greater than zero")
        Double radiusKm
) {
}
