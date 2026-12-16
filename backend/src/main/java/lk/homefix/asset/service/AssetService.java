package lk.homefix.asset.service;

import lk.homefix.asset.domain.Asset;
import lk.homefix.asset.dto.AssetResponse;
import lk.homefix.asset.dto.UpsertAssetRequest;
import lk.homefix.asset.repo.AssetRepository;
import lk.homefix.common.exception.NotFoundException;
import lk.homefix.property.service.PropertyService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

/**
 * Creates, lists, updates, and deletes assets for properties owned by authenticated customers.
 */
@Service
@PreAuthorize("hasRole('CUSTOMER')")
public class AssetService {

    private final AssetRepository assetRepository;
    private final PropertyService propertyService;

    /**
     * Creates asset operations with the asset repository and property ownership service.
     *
     * @param assetRepository property asset persistence port
     * @param propertyService property module ownership checks
     */
    public AssetService(AssetRepository assetRepository, PropertyService propertyService) {
        this.assetRepository = assetRepository;
        this.propertyService = propertyService;
    }

    /**
     * Lists assets under a property after confirming that the caller owns that property.
     *
     * @param ownerId account UUID from the validated JWT principal
     * @param propertyId requested property UUID
     * @return assets for the property, newest first
     */
    @Transactional(readOnly = true)
    public List<AssetResponse> listOwnPropertyAssets(UUID ownerId, UUID propertyId) {
        propertyService.requireOwnedProperty(ownerId, propertyId);
        return assetRepository.findAllByPropertyIdOrderByCreatedAtDesc(propertyId)
                .stream()
                .map(AssetResponse::from)
                .toList();
    }

    /**
     * Registers an asset under a property after confirming that the caller owns that property.
     *
     * @param ownerId account UUID from the validated JWT principal
     * @param propertyId requested property UUID
     * @param request validated asset fields
     * @return created owner-facing asset representation
     */
    @Transactional
    public AssetResponse createOwnPropertyAsset(UUID ownerId, UUID propertyId, UpsertAssetRequest request) {
        propertyService.requireOwnedProperty(ownerId, propertyId);
        Asset asset = new Asset(
                propertyId,
                request.name().trim(),
                request.category().trim(),
                normalizeOptional(request.brand()),
                normalizeOptional(request.model()),
                request.installDate(),
                request.warrantyExpiryDate(),
                normalizeOptional(request.notes())
        );
        return AssetResponse.from(assetRepository.save(asset));
    }

    /**
     * Replaces editable fields on one asset after confirming ownership of its property.
     *
     * @param ownerId account UUID from the validated JWT principal
     * @param assetId requested asset UUID
     * @param request validated replacement asset fields
     * @return updated owner-facing asset representation
     * @throws NotFoundException when the asset is absent or its property is not owned by the caller
     */
    @Transactional
    public AssetResponse updateOwnAsset(UUID ownerId, UUID assetId, UpsertAssetRequest request) {
        Asset asset = findAsset(assetId);
        propertyService.requireOwnedProperty(ownerId, asset.getPropertyId());
        applyEditableFields(asset, request);
        return AssetResponse.from(assetRepository.save(asset));
    }

    /**
     * Deletes one asset after confirming ownership of its property.
     *
     * @param ownerId account UUID from the validated JWT principal
     * @param assetId requested asset UUID
     * @throws NotFoundException when the asset is absent or its property is not owned by the caller
     */
    @Transactional
    public void deleteOwnAsset(UUID ownerId, UUID assetId) {
        Asset asset = findAsset(assetId);
        propertyService.requireOwnedProperty(ownerId, asset.getPropertyId());
        assetRepository.delete(asset);
    }

    /**
     * Loads an asset or reports it as absent without exposing repository details.
     *
     * @param assetId requested asset UUID
     * @return matching asset
     * @throws NotFoundException when no asset has the requested UUID
     */
    private Asset findAsset(UUID assetId) {
        return assetRepository.findById(assetId)
                .orElseThrow(() -> new NotFoundException("Asset was not found"));
    }

    /** Applies editable values while preserving the asset's property relationship. */
    private void applyEditableFields(Asset asset, UpsertAssetRequest request) {
        asset.setName(request.name().trim());
        asset.setCategory(request.category().trim());
        asset.setBrand(normalizeOptional(request.brand()));
        asset.setModel(normalizeOptional(request.model()));
        asset.setInstallDate(request.installDate());
        asset.setWarrantyExpiryDate(request.warrantyExpiryDate());
        asset.setNotes(normalizeOptional(request.notes()));
    }

    /** Normalizes optional user-provided text to null when it contains only whitespace. */
    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
