package com.tatu.traceability.location;

import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.common.exception.ResourceNotFoundException;
import com.tatu.traceability.location.dto.LocationRequest;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LocationServiceTest {
    private final LocationRepository locations = mock(LocationRepository.class);
    private final ItemRepository items = mock(ItemRepository.class);
    private final LocationService service = new LocationService(locations, items);

    @Test
    void createsWithoutTypeAndPreservesExistingTypeWhenRenaming() {
        when(locations.save(any(Location.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var created = service.create(new LocationRequest(" Cocina ", null));
        assertEquals("Cocina", created.name());
        assertEquals("Ambiente", created.typeDisplayName());

        var existing = Location.builder().id(1).name("Cocina").type("REFRIGERATED").build();
        when(locations.findById(1)).thenReturn(Optional.of(existing));
        var updated = service.update(1, new LocationRequest(" Heladera ", null));
        assertEquals("Heladera", updated.name());
        assertEquals("Refrigerado", updated.typeDisplayName());
    }

    @Test
    void createsAndUpdatesStorageCondition() {
        when(locations.save(any(Location.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var created = service.create(new LocationRequest("Alacena", LocationType.AMBIENT));
        assertEquals("Ambiente", created.typeDisplayName());

        var existing = Location.builder().id(1).name("Heladera").type("AMBIENT").build();
        when(locations.findById(1)).thenReturn(Optional.of(existing));
        var updated = service.update(1, new LocationRequest("Heladera", LocationType.REFRIGERATED));
        assertEquals("Refrigerado", updated.typeDisplayName());
    }

    @Test
    void deletesOnlyUnassignedLocation() {
        var location = Location.builder().id(1).name("Cocina").type("AMBIENT").build();
        when(locations.findByIdForUpdate(1)).thenReturn(Optional.of(location));

        service.delete(1);

        var order = inOrder(items, locations);
        order.verify(locations).findByIdForUpdate(1);
        order.verify(items).existsByLocationId(1);
        order.verify(locations).delete(location);
        order.verify(locations).flush();
    }

    @Test
    void refusesToDeleteLocationReferencedByAnyItem() {
        var location = Location.builder().id(1).name("Cocina").type("AMBIENT").build();
        when(locations.findByIdForUpdate(1)).thenReturn(Optional.of(location));
        when(items.existsByLocationId(1)).thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> service.delete(1));
        verify(locations, never()).delete(any());
    }

    @Test
    void propagatesForeignKeyFailureDuringDeletion() {
        var location = Location.builder().id(1).name("Cocina").type("AMBIENT").build();
        when(locations.findByIdForUpdate(1)).thenReturn(Optional.of(location));
        doThrow(new DataIntegrityViolationException("foreign key")).when(locations).flush();

        assertThrows(DataIntegrityViolationException.class, () -> service.delete(1));
    }

    @Test
    void deletingMissingLocationIsNotFound() {
        when(locations.findByIdForUpdate(1)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.delete(1));
        verify(items, never()).existsByLocationId(any());
    }

    @Test
    void includesProductCountsForListsAndSingleLocation() {
        var fridge = Location.builder().id(1).name("Heladera").type("REFRIGERATED").active(true).build();
        var empty = Location.builder().id(2).name("Depósito").type("AMBIENT").active(true).build();
        var count = mock(ItemRepository.LocationProductCount.class);
        when(count.getLocationId()).thenReturn(1);
        when(count.getProductCount()).thenReturn(2L);
        when(locations.findAll()).thenReturn(List.of(fridge, empty));
        when(locations.findByActiveTrue()).thenReturn(List.of(fridge, empty));
        when(locations.findById(1)).thenReturn(Optional.of(fridge));
        when(items.countActiveProductsByLocation()).thenReturn(List.of(count));
        when(items.countActiveProductsAtLocation(1)).thenReturn(2L);

        assertEquals(List.of(2L, 0L), service.listAll().stream().map(result -> result.productCount()).toList());
        assertEquals(List.of(2L, 0L), service.listActive().stream().map(result -> result.productCount()).toList());
        assertEquals(2L, service.findById(1).productCount());
        when(locations.save(any(Location.class))).thenAnswer(invocation -> invocation.getArgument(0));
        assertEquals(2L, service.update(1, new LocationRequest("Frío", null)).productCount());
        assertEquals(0L, service.create(new LocationRequest("Nueva", null)).productCount());
    }
}
