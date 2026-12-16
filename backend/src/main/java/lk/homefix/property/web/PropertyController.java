package lk.homefix.property.web;

import jakarta.validation.Valid;
import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.property.dto.PropertyResponse;
import lk.homefix.property.dto.UpsertPropertyRequest;
import lk.homefix.property.service.PropertyService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;

/**
 * Customer endpoints for creating and listing owned properties.
 */
@RestController
@RequestMapping("/api/v1/properties")
@PreAuthorize("hasRole('CUSTOMER')")
public class PropertyController {

    private final PropertyService propertyService;

    /**
     * Creates the property controller.
     *
     * @param propertyService owner-scoped property operations
     */
    public PropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    /**
     * Lists properties belonging to the authenticated customer.
     *
     * @param principal validated JWT account principal
     * @return the customer's property list
     */
    @GetMapping
    public List<PropertyResponse> listMine(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return propertyService.listOwnProperties(principal.id());
    }

    /**
     * Creates a property owned by the authenticated customer.
     *
     * @param principal validated JWT account principal
     * @param request validated property fields including the selected map pin
     * @return created property with HTTP 201
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PropertyResponse createMine(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody UpsertPropertyRequest request
    ) {
        return propertyService.createOwnProperty(principal.id(), request);
    }

    /**
     * Gets one property belonging to the authenticated customer.
     *
     * @param principal validated JWT account principal
     * @param propertyId requested property UUID
     * @return owner-facing property representation
     */
    @GetMapping("/{propertyId}")
    public PropertyResponse getMine(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable("propertyId") UUID propertyId
    ) {
        return propertyService.getOwnProperty(principal.id(), propertyId);
    }

    /**
     * Replaces editable fields on one property belonging to the authenticated customer.
     *
     * @param principal validated JWT account principal
     * @param propertyId requested property UUID
     * @param request validated replacement property fields
     * @return updated owner-facing property representation
     */
    @PutMapping("/{propertyId}")
    public PropertyResponse updateMine(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable("propertyId") UUID propertyId,
            @Valid @RequestBody UpsertPropertyRequest request
    ) {
        return propertyService.updateOwnProperty(principal.id(), propertyId, request);
    }

    /**
     * Deletes one property belonging to the authenticated customer.
     *
     * @param principal validated JWT account principal
     * @param propertyId requested property UUID
     */
    @DeleteMapping("/{propertyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMine(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable("propertyId") UUID propertyId
    ) {
        propertyService.deleteOwnProperty(principal.id(), propertyId);
    }
}
