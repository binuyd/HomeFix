package lk.homefix.property.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.property.domain.Property;
import lk.homefix.property.dto.UpsertPropertyRequest;
import lk.homefix.property.repo.PropertyRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Verifies property creation and listing stay scoped to the authenticated owner ID.
 */
@ExtendWith(MockitoExtension.class)
class PropertyServiceTest {

    @Mock
    private PropertyRepository propertyRepository;

    /**
     * Creates a property with the supplied owner ID and normalized user-entered fields.
     */
    @Test
    @DisplayName("property creation uses the authenticated owner and trims fields")
    void createsPropertyForOwner() {
        UUID ownerId = UUID.fromString("141d52f4-39b9-44e9-80a4-63e34bb41082");
        when(propertyRepository.save(any(Property.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = new PropertyService(propertyRepository).createOwnProperty(
                ownerId,
                new UpsertPropertyRequest(
                        " Home ", " 1 Main Street ", " Colombo ", " Colombo ",
                        6.9271, 79.8612, " HOUSE ", "  Gate code note  "
                )
        );

        assertThat(response.name()).isEqualTo("Home");
        assertThat(response.notes()).isEqualTo("Gate code note");
        verify(propertyRepository).save(org.mockito.ArgumentMatchers.argThat(property ->
                property.getOwnerId().equals(ownerId)
                        && property.getLatitude() == 6.9271
                        && property.getLongitude() == 79.8612
        ));
    }

    /**
     * Queries property rows using only the authenticated owner UUID.
     */
    @Test
    @DisplayName("property listing filters by the supplied owner ID")
    void listsOnlyOwnedProperties() {
        UUID ownerId = UUID.fromString("141d52f4-39b9-44e9-80a4-63e34bb41082");
        when(propertyRepository.findAllByOwnerIdOrderByCreatedAtDesc(ownerId)).thenReturn(List.of());

        assertThat(new PropertyService(propertyRepository).listOwnProperties(ownerId)).isEmpty();
        verify(propertyRepository).findAllByOwnerIdOrderByCreatedAtDesc(ownerId);
    }

    /**
     * Updates editable fields after loading the row with both its ID and authenticated owner ID.
     */
    @Test
    @DisplayName("property update scopes lookup to owner and preserves ownership")
    void updatesOnlyOwnedProperty() {
        UUID ownerId = UUID.fromString("141d52f4-39b9-44e9-80a4-63e34bb41082");
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        Property property = new Property(ownerId, "Old", "Old road", "Colombo", "Colombo",
                6.9, 79.8, "HOUSE", "old note");
        when(propertyRepository.findByIdAndOwnerId(propertyId, ownerId)).thenReturn(Optional.of(property));
        when(propertyRepository.save(property)).thenReturn(property);

        var response = new PropertyService(propertyRepository).updateOwnProperty(
                ownerId,
                propertyId,
                new UpsertPropertyRequest(" New ", " New road ", " Kandy ", " Kandy ",
                        7.29, 80.63, " APARTMENT ", "  updated note  ")
        );

        assertThat(response.name()).isEqualTo("New");
        assertThat(response.city()).isEqualTo("Kandy");
        assertThat(response.notes()).isEqualTo("updated note");
        assertThat(property.getOwnerId()).isEqualTo(ownerId);
        verify(propertyRepository).findByIdAndOwnerId(propertyId, ownerId);
        verify(propertyRepository).save(property);
    }

    /**
     * Ensures customer B cannot read customer A's property through the owner-scoped lookup.
     */
    @Test
    @DisplayName("customer B cannot read customer A's property")
    void customerBCannotReadCustomerAProperty() {
        UUID customerAId = UUID.fromString("141d52f4-39b9-44e9-80a4-63e34bb41082");
        UUID customerBId = UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547");
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        when(propertyRepository.findByIdAndOwnerId(propertyId, customerBId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new PropertyService(propertyRepository).getOwnProperty(customerBId, propertyId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Property was not found");

        verify(propertyRepository).findByIdAndOwnerId(propertyId, customerBId);
        verifyNoMoreInteractions(propertyRepository);
    }

    /**
     * Ensures customer B cannot update customer A's property or trigger a persistence write.
     */
    @Test
    @DisplayName("customer B cannot edit customer A's property")
    void customerBCannotEditCustomerAProperty() {
        UUID customerBId = UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547");
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        when(propertyRepository.findByIdAndOwnerId(propertyId, customerBId)).thenReturn(Optional.empty());
        UpsertPropertyRequest attemptedChanges = new UpsertPropertyRequest(
                "Hijacked", "2 Main Street", "Kandy", "Kandy", 7.29, 80.63, "HOUSE", null
        );

        assertThatThrownBy(() -> new PropertyService(propertyRepository)
                .updateOwnProperty(customerBId, propertyId, attemptedChanges))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Property was not found");

        verify(propertyRepository).findByIdAndOwnerId(propertyId, customerBId);
        verifyNoMoreInteractions(propertyRepository);
    }

    /**
     * Ensures customer B cannot delete customer A's property or trigger a delete operation.
     */
    @Test
    @DisplayName("customer B cannot delete customer A's property")
    void customerBCannotDeleteCustomerAProperty() {
        UUID customerBId = UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547");
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        when(propertyRepository.findByIdAndOwnerId(propertyId, customerBId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new PropertyService(propertyRepository).deleteOwnProperty(customerBId, propertyId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Property was not found");

        verify(propertyRepository).findByIdAndOwnerId(propertyId, customerBId);
        verifyNoMoreInteractions(propertyRepository);
    }
}
