package lk.homefix.asset.web;

import jakarta.validation.Valid;
import lk.homefix.asset.dto.AssetResponse;
import lk.homefix.asset.dto.UpsertAssetRequest;
import lk.homefix.asset.service.AssetService;
import lk.homefix.auth.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;

/**
 * Customer endpoints for managing assets under owned properties.
 */
@RestController
@RequestMapping("/api/v1/properties/{propertyId}/assets")
@PreAuthorize("hasRole('CUSTOMER')")
public class AssetController {

    private final AssetService assetService;

    /**
     * Creates the asset controller.
     *
     * @param assetService owner-scoped asset operations
     */
    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    /**
     * Lists assets under the authenticated customer's property.
     *
     * @param principal validated JWT account principal
     * @param propertyId requested property UUID
     * @return the property's assets
     */
    @GetMapping
    public List<AssetResponse> listMine(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable("propertyId") UUID propertyId
    ) {
        return assetService.listOwnPropertyAssets(principal.id(), propertyId);
    }

    /**
     * Registers an asset under the authenticated customer's property.
     *
     * @param principal validated JWT account principal
     * @param propertyId requested property UUID
     * @param request validated asset fields
     * @return created asset with HTTP 201
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssetResponse createMine(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable("propertyId") UUID propertyId,
            @Valid @RequestBody UpsertAssetRequest request
    ) {
        return assetService.createOwnPropertyAsset(principal.id(), propertyId, request);
    }

}
