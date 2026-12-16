package lk.homefix.asset.web;

import jakarta.validation.Valid;
import lk.homefix.asset.dto.AssetResponse;
import lk.homefix.asset.dto.UpsertAssetRequest;
import lk.homefix.asset.service.AssetService;
import lk.homefix.auth.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

/**
 * Customer endpoints for updating and deleting individual assets.
 */
@RestController
@RequestMapping("/api/v1/assets")
@PreAuthorize("hasRole('CUSTOMER')")
public class AssetItemController {

    private final AssetService assetService;

    /**
     * Creates the individual asset controller.
     *
     * @param assetService owner-scoped asset operations
     */
    public AssetItemController(AssetService assetService) {
        this.assetService = assetService;
    }

    /**
     * Replaces editable details for an asset owned through one of the customer's properties.
     *
     * @param principal validated JWT account principal
     * @param assetId requested asset UUID
     * @param request validated replacement asset fields
     * @return updated owner-facing asset representation
     */
    @PutMapping("/{assetId}")
    public AssetResponse updateMine(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable("assetId") UUID assetId,
            @Valid @RequestBody UpsertAssetRequest request
    ) {
        return assetService.updateOwnAsset(principal.id(), assetId, request);
    }

    /**
     * Deletes an asset owned through one of the customer's properties.
     *
     * @param principal validated JWT account principal
     * @param assetId requested asset UUID
     */
    @DeleteMapping("/{assetId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMine(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable("assetId") UUID assetId
    ) {
        assetService.deleteOwnAsset(principal.id(), assetId);
    }
}
