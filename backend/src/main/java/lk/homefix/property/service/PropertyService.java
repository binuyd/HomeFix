package lk.homefix.property.service;

import lk.homefix.property.domain.Property;
import lk.homefix.common.exception.NotFoundException;
import lk.homefix.property.dto.PropertyResponse;
import lk.homefix.property.dto.UpsertPropertyRequest;
import lk.homefix.property.repo.PropertyRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

/**
 * Creates and lists properties for their authenticated customer owners.
 */
@Service
@PreAuthorize("hasRole('CUSTOMER')")
public class PropertyService {

    private final PropertyRepository propertyRepository;

    /**
     * Creates property operations with the property persistence port.
     *
     * @param propertyRepository customer property persistence port
     */
    public PropertyService(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }

    /**
     * Lists properties owned by the authenticated customer.
     *
     * @param ownerId account UUID from the validated JWT principal
     * @return owned property representations newest first
     */
    @Transactional(readOnly = true)
    public List<PropertyResponse> listOwnProperties(UUID ownerId) {
        return propertyRepository.findAllByOwnerIdOrderByCreatedAtDesc(ownerId)
                .stream()
                .map(PropertyResponse::from)
                .toList();
    }

    /**
     * Creates a property for the authenticated customer using the selected map pin.
     *
     * @param ownerId account UUID from the validated JWT principal
     * @param request validated property fields
     * @return created owner-facing property representation
     */
    @Transactional
    public PropertyResponse createOwnProperty(UUID ownerId, UpsertPropertyRequest request) {
        Property property = new Property(
                ownerId,
                request.name().trim(),
                request.addressLine().trim(),
                request.city().trim(),
                request.district().trim(),
                request.latitude(),
                request.longitude(),
                request.propertyType().trim(),
                normalizeOptionalNotes(request.notes())
        );
        return PropertyResponse.from(propertyRepository.save(property));
    }

    /**
     * Gets one property only when it belongs to the authenticated customer.
     *
     * @param ownerId account UUID from the validated JWT principal
     * @param propertyId requested property UUID
     * @return owner-facing property representation
     * @throws NotFoundException when the property is absent or owned by another customer
     */
    @Transactional(readOnly = true)
    public PropertyResponse getOwnProperty(UUID ownerId, UUID propertyId) {
        return PropertyResponse.from(findOwnedProperty(ownerId, propertyId));
    }

    /**
     * Confirms a property belongs to the supplied authenticated customer for another module's operation.
     *
     * @param ownerId account UUID from the validated JWT principal
     * @param propertyId requested property UUID
     * @throws NotFoundException when the property is absent or owned by another customer
     */
    @Transactional(readOnly = true)
    public void requireOwnedProperty(UUID ownerId, UUID propertyId) {
        findOwnedProperty(ownerId, propertyId);
    }

    /**
     * Replaces editable fields on one property owned by the authenticated customer.
     *
     * @param ownerId account UUID from the validated JWT principal
     * @param propertyId requested property UUID
     * @param request validated replacement property fields
     * @return updated owner-facing property representation
     * @throws NotFoundException when the property is absent or owned by another customer
     */
    @Transactional
    public PropertyResponse updateOwnProperty(UUID ownerId, UUID propertyId, UpsertPropertyRequest request) {
        Property property = findOwnedProperty(ownerId, propertyId);
        applyEditableFields(property, request);
        return PropertyResponse.from(propertyRepository.save(property));
    }

    /**
     * Deletes one property only when it belongs to the authenticated customer.
     *
     * @param ownerId account UUID from the validated JWT principal
     * @param propertyId requested property UUID
     * @throws NotFoundException when the property is absent or owned by another customer
     */
    @Transactional
    public void deleteOwnProperty(UUID ownerId, UUID propertyId) {
        propertyRepository.delete(findOwnedProperty(ownerId, propertyId));
    }

    /**
     * Loads a property through its owner-scoped repository query so other customers cannot access it.
     *
     * @param ownerId account UUID from the validated JWT principal
     * @param propertyId requested property UUID
     * @return matching owned property
     * @throws NotFoundException when no property matches both IDs
     */
    private Property findOwnedProperty(UUID ownerId, UUID propertyId) {
        return propertyRepository.findByIdAndOwnerId(propertyId, ownerId)
                .orElseThrow(() -> new NotFoundException("Property was not found"));
    }

    /** Applies the validated replacement fields while preserving the property's immutable owner. */
    private void applyEditableFields(Property property, UpsertPropertyRequest request) {
        property.setName(request.name().trim());
        property.setAddressLine(request.addressLine().trim());
        property.setCity(request.city().trim());
        property.setDistrict(request.district().trim());
        property.setLatitude(request.latitude());
        property.setLongitude(request.longitude());
        property.setPropertyType(request.propertyType().trim());
        property.setNotes(normalizeOptionalNotes(request.notes()));
    }

    private String normalizeOptionalNotes(String notes) {
        if (notes == null || notes.isBlank()) {
            return null;
        }
        return notes.trim();
    }
}
