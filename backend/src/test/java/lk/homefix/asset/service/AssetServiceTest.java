package lk.homefix.asset.service;

import lk.homefix.asset.domain.Asset;
import lk.homefix.asset.dto.UpsertAssetRequest;
import lk.homefix.asset.repo.AssetRepository;
import lk.homefix.common.exception.NotFoundException;
import lk.homefix.property.service.PropertyService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Verifies asset reads and writes are gated by the property module's owner check.
 */
@ExtendWith(MockitoExtension.class)
class AssetServiceTest {

    @Mock
    private AssetRepository assetRepository;

    @Mock
    private PropertyService propertyService;

    /**
     * Creates an asset only after ownership succeeds and normalizes optional fields.
     */
    @Test
    @DisplayName("asset creation verifies property ownership and trims asset fields")
    void createsAssetForOwnedProperty() {
        UUID ownerId = UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547");
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        when(assetRepository.save(any(Asset.class))).thenAnswer(invocation -> invocation.getArgument(0));
        UpsertAssetRequest request = new UpsertAssetRequest(
                " Living room AC ", " AC ", " Brand ", " Model X ",
                LocalDate.of(2022, 1, 10), LocalDate.of(2027, 1, 10), "  serviced yearly  "
        );

        var response = new AssetService(assetRepository, propertyService)
                .createOwnPropertyAsset(ownerId, propertyId, request);

        assertThat(response.propertyId()).isEqualTo(propertyId);
        assertThat(response.name()).isEqualTo("Living room AC");
        assertThat(response.category()).isEqualTo("AC");
        assertThat(response.brand()).isEqualTo("Brand");
        assertThat(response.warrantyExpiryDate()).isEqualTo(LocalDate.of(2027, 1, 10));
        InOrder order = inOrder(propertyService, assetRepository);
        order.verify(propertyService).requireOwnedProperty(ownerId, propertyId);
        order.verify(assetRepository).save(any(Asset.class));
    }

    /**
     * Lists assets only after the property ownership check completes.
     */
    @Test
    @DisplayName("asset listing verifies ownership before reading assets")
    void listsAssetsForOwnedProperty() {
        UUID ownerId = UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547");
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        when(assetRepository.findAllByPropertyIdOrderByCreatedAtDesc(propertyId)).thenReturn(List.of());

        assertThat(new AssetService(assetRepository, propertyService)
                .listOwnPropertyAssets(ownerId, propertyId)).isEmpty();

        InOrder order = inOrder(propertyService, assetRepository);
        order.verify(propertyService).requireOwnedProperty(ownerId, propertyId);
        order.verify(assetRepository).findAllByPropertyIdOrderByCreatedAtDesc(propertyId);
    }

    /**
     * Stops a foreign property request before the asset repository can read or write data.
     */
    @Test
    @DisplayName("asset operations stop when the caller does not own the property")
    void refusesAssetCreationForPropertyNotOwnedByCaller() {
        UUID callerId = UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547");
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        org.mockito.Mockito.doThrow(new NotFoundException("Property was not found"))
                .when(propertyService).requireOwnedProperty(callerId, propertyId);

        assertThatThrownBy(() -> new AssetService(assetRepository, propertyService).createOwnPropertyAsset(
                callerId,
                propertyId,
                new UpsertAssetRequest("AC", "AC", null, null, null, null, null)
        )).isInstanceOf(NotFoundException.class);

        verify(propertyService).requireOwnedProperty(callerId, propertyId);
        verifyNoInteractions(assetRepository);
    }

    /**
     * Stops a foreign property listing before querying any asset rows.
     */
    @Test
    @DisplayName("asset listing is denied when the caller does not own the property")
    void refusesAssetListingForPropertyNotOwnedByCaller() {
        UUID callerId = UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547");
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        org.mockito.Mockito.doThrow(new NotFoundException("Property was not found"))
                .when(propertyService).requireOwnedProperty(callerId, propertyId);

        assertThatThrownBy(() -> new AssetService(assetRepository, propertyService)
                .listOwnPropertyAssets(callerId, propertyId))
                .isInstanceOf(NotFoundException.class);

        verify(propertyService).requireOwnedProperty(callerId, propertyId);
        verifyNoInteractions(assetRepository);
    }

    /**
     * Updates an asset only after checking ownership of the property UUID stored on that asset.
     */
    @Test
    @DisplayName("asset update checks its parent property and preserves the property link")
    void updatesOwnedAsset() {
        UUID ownerId = UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547");
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        UUID assetId = UUID.fromString("3d9a55dc-a42e-4f47-8fea-594eea6f35b7");
        Asset asset = new Asset(propertyId, "Old AC", "AC", null, null,
                null, null, null);
        when(assetRepository.findById(assetId)).thenReturn(Optional.of(asset));
        when(assetRepository.save(asset)).thenReturn(asset);

        var response = new AssetService(assetRepository, propertyService).updateOwnAsset(
                ownerId,
                assetId,
                new UpsertAssetRequest(" New AC ", " AC ", " Brand ", " Model ",
                        null, LocalDate.of(2027, 3, 1), " note ")
        );

        assertThat(response.name()).isEqualTo("New AC");
        assertThat(response.propertyId()).isEqualTo(propertyId);
        assertThat(response.warrantyExpiryDate()).isEqualTo(LocalDate.of(2027, 3, 1));
        InOrder order = inOrder(assetRepository, propertyService);
        order.verify(assetRepository).findById(assetId);
        order.verify(propertyService).requireOwnedProperty(ownerId, propertyId);
        order.verify(assetRepository).save(asset);
    }

    /**
     * Deletes an asset only after checking ownership of the property UUID stored on that asset.
     */
    @Test
    @DisplayName("asset deletion checks its parent property before deleting")
    void deletesOwnedAsset() {
        UUID ownerId = UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547");
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        UUID assetId = UUID.fromString("3d9a55dc-a42e-4f47-8fea-594eea6f35b7");
        Asset asset = new Asset(propertyId, "AC", "AC", null, null, null, null, null);
        when(assetRepository.findById(assetId)).thenReturn(Optional.of(asset));

        new AssetService(assetRepository, propertyService).deleteOwnAsset(ownerId, assetId);

        InOrder order = inOrder(assetRepository, propertyService);
        order.verify(assetRepository).findById(assetId);
        order.verify(propertyService).requireOwnedProperty(ownerId, propertyId);
        order.verify(assetRepository).delete(asset);
    }

    /**
     * Prevents customer B from editing customer A's asset after its parent ownership check fails.
     */
    @Test
    @DisplayName("customer B cannot edit an asset under customer A's property")
    void refusesUpdateOfAssetUnderPropertyNotOwnedByCaller() {
        UUID customerBId = UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547");
        UUID customerAPropertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        UUID assetId = UUID.fromString("3d9a55dc-a42e-4f47-8fea-594eea6f35b7");
        Asset asset = new Asset(customerAPropertyId, "AC", "AC", null, null, null, null, null);
        when(assetRepository.findById(assetId)).thenReturn(Optional.of(asset));
        org.mockito.Mockito.doThrow(new NotFoundException("Property was not found"))
                .when(propertyService).requireOwnedProperty(customerBId, customerAPropertyId);

        assertThatThrownBy(() -> new AssetService(assetRepository, propertyService).updateOwnAsset(
                customerBId,
                assetId,
                new UpsertAssetRequest("Hijacked", "AC", null, null, null, null, null)
        )).isInstanceOf(NotFoundException.class);

        verify(assetRepository).findById(assetId);
        verify(propertyService).requireOwnedProperty(customerBId, customerAPropertyId);
        verifyNoMoreInteractions(assetRepository);
    }

    /**
     * Prevents customer B from deleting customer A's asset after its parent ownership check fails.
     */
    @Test
    @DisplayName("customer B cannot delete an asset under customer A's property")
    void refusesDeleteOfAssetUnderPropertyNotOwnedByCaller() {
        UUID customerBId = UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547");
        UUID customerAPropertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        UUID assetId = UUID.fromString("3d9a55dc-a42e-4f47-8fea-594eea6f35b7");
        Asset asset = new Asset(customerAPropertyId, "AC", "AC", null, null, null, null, null);
        when(assetRepository.findById(assetId)).thenReturn(Optional.of(asset));
        org.mockito.Mockito.doThrow(new NotFoundException("Property was not found"))
                .when(propertyService).requireOwnedProperty(customerBId, customerAPropertyId);

        assertThatThrownBy(() -> new AssetService(assetRepository, propertyService)
                .deleteOwnAsset(customerBId, assetId))
                .isInstanceOf(NotFoundException.class);

        verify(assetRepository).findById(assetId);
        verify(propertyService).requireOwnedProperty(customerBId, customerAPropertyId);
        verifyNoMoreInteractions(assetRepository);
    }
}
