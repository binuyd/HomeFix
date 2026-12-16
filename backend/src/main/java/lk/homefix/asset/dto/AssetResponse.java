package lk.homefix.asset.dto;

import lk.homefix.asset.domain.Asset;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Asset details returned to the authenticated property owner.
 *
 * @param id asset UUID
 * @param propertyId owning property UUID
 * @param name asset label
 * @param category asset category
 * @param brand manufacturer, when known
 * @param model model name or number, when known
 * @param installDate installation date, when known
 * @param warrantyExpiryDate warranty expiry date, when known
 * @param notes optional owner notes
 */
public record AssetResponse(
        UUID id,
        UUID propertyId,
        String name,
        String category,
        String brand,
        String model,
        LocalDate installDate,
        LocalDate warrantyExpiryDate,
        String notes
) {

    /**
     * Maps a persisted asset to its owner-facing API representation.
     *
     * @param asset persisted property asset
     * @return API representation
     */
    public static AssetResponse from(Asset asset) {
        return new AssetResponse(
                asset.getId(),
                asset.getPropertyId(),
                asset.getName(),
                asset.getCategory(),
                asset.getBrand(),
                asset.getModel(),
                asset.getInstallDate(),
                asset.getWarrantyExpiryDate(),
                asset.getNotes()
        );
    }
}
