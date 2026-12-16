package lk.homefix.property.dto;

import lk.homefix.property.domain.Property;
import java.util.UUID;

/**
 * Property response for its authenticated owner.
 *
 * @param id property UUID
 * @param name customer-provided property label
 * @param addressLine street address or address line
 * @param city city or town name
 * @param district district name
 * @param latitude selected map-pin latitude
 * @param longitude selected map-pin longitude
 * @param propertyType property type label
 * @param notes optional owner notes
 */
public record PropertyResponse(
        UUID id,
        String name,
        String addressLine,
        String city,
        String district,
        double latitude,
        double longitude,
        String propertyType,
        String notes
) {

    /**
     * Maps a persisted property to the owner-facing API representation.
     *
     * @param property persisted customer property
     * @return API representation without the owner UUID
     */
    public static PropertyResponse from(Property property) {
        return new PropertyResponse(
                property.getId(),
                property.getName(),
                property.getAddressLine(),
                property.getCity(),
                property.getDistrict(),
                property.getLatitude(),
                property.getLongitude(),
                property.getPropertyType(),
                property.getNotes()
        );
    }
}
