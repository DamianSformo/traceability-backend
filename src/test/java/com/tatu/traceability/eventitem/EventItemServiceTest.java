package com.tatu.traceability.eventitem;

import com.tatu.traceability.event.Event;
import com.tatu.traceability.event.EventRepository;
import com.tatu.traceability.eventitem.dto.EventItemRequest;
import com.tatu.traceability.eventitem.dto.TransformationOutputRequest;
import com.tatu.traceability.item.dto.ItemDetailResponse;
import com.tatu.traceability.batch.Batch;
import com.tatu.traceability.item.Item;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.location.Location;
import com.tatu.traceability.location.LocationRepository;
import com.tatu.traceability.product.Product;
import com.tatu.traceability.product.BaseUnit;
import com.tatu.traceability.common.exception.ResourceNotFoundException;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EventItemServiceTest {
    @Test
    void correctionsUpdateQuantityAndRecordBeforeAndAfter() {
        var events = mock(EventRepository.class);
        var items = mock(ItemRepository.class);
        var eventItems = mock(EventItemRepository.class);
        var service = new EventItemService(eventItems, events, items, mock(LocationRepository.class));
        var increase = Event.builder().id(1L).role(EventItemRole.AJUSTE_POSITIVO).build();
        var decrease = Event.builder().id(3L).role(EventItemRole.AJUSTE_NEGATIVO).build();
        var item = Item.builder().id(2L).name("Item").currentQuantity(BigDecimal.TEN)
                .product(Product.builder().baseUnit(BaseUnit.KG).build()).build();
        when(events.findById(1L)).thenReturn(Optional.of(increase));
        when(events.findById(3L)).thenReturn(Optional.of(decrease));
        when(items.findActiveByIdForUpdate(2L)).thenReturn(Optional.of(item));
        when(eventItems.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(new EventItemRequest(1L, 2L, "Item", new BigDecimal("2"), null, false, null, null));
        service.create(new EventItemRequest(3L, 2L, "Item", BigDecimal.ONE, null, false, null, null));

        var captured = ArgumentCaptor.forClass(EventItem.class);
        verify(eventItems, times(2)).save(captured.capture());
        assertEquals(new BigDecimal("10"), captured.getAllValues().get(0).getQuantityBefore());
        assertEquals(new BigDecimal("12"), captured.getAllValues().get(0).getQuantityAfter());
        assertEquals(new BigDecimal("12"), captured.getAllValues().get(1).getQuantityBefore());
        assertEquals(new BigDecimal("11"), captured.getAllValues().get(1).getQuantityAfter());
        assertEquals(new BigDecimal("11"), item.getCurrentQuantity());
    }

    @Test
    void cannotCreateEventsForInactiveItems() {
        var events = mock(EventRepository.class);
        var items = mock(ItemRepository.class);
        var eventItems = mock(EventItemRepository.class);
        var service = new EventItemService(eventItems, events, items, mock(LocationRepository.class));
        when(events.findById(1L)).thenReturn(Optional.of(Event.builder().id(1L).build()));
        when(items.findActiveByIdForUpdate(2L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.create(new EventItemRequest(
                1L, 2L, "Item", BigDecimal.ONE, null, false, null, null)));
        verify(items, org.mockito.Mockito.never()).save(any());
        verify(eventItems, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void rejectsExcessPrecisionInSourceAndOutputQuantities() {
        var events = mock(EventRepository.class);
        var items = mock(ItemRepository.class);
        var eventItems = mock(EventItemRepository.class);
        var service = new EventItemService(eventItems, events, items, mock(LocationRepository.class));
        var item = Item.builder().id(2L).name("Caja").currentQuantity(new BigDecimal("10"))
                .product(Product.builder().baseUnit(BaseUnit.L).build()).build();
        when(events.findById(1L)).thenReturn(Optional.of(Event.builder().id(1L).role(EventItemRole.CREACION_ITEM).build()));
        when(items.findActiveByIdForUpdate(2L)).thenReturn(Optional.of(item));
        when(eventItems.findByEventId(1L)).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () -> service.create(new EventItemRequest(
                1L, 2L, "Caja", new BigDecimal("0.1234"), null, false, null,
                new TransformationOutputRequest("Nuevo", BigDecimal.ONE, null, null))));
        assertThrows(IllegalArgumentException.class, () -> service.create(new EventItemRequest(
                1L, 2L, "Caja", BigDecimal.ONE, null, false, null,
                new TransformationOutputRequest("Nuevo", new BigDecimal("0.1234"), null, null))));
        verify(items, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void rejectsFractionalSourceAndOutputQuantitiesForUnits() {
        var events = mock(EventRepository.class);
        var items = mock(ItemRepository.class);
        var eventItems = mock(EventItemRepository.class);
        var service = new EventItemService(eventItems, events, items, mock(LocationRepository.class));
        var item = Item.builder().id(2L).name("Caja").currentQuantity(new BigDecimal("10"))
                .product(Product.builder().baseUnit(BaseUnit.UNIT).build()).build();
        when(events.findById(1L)).thenReturn(Optional.of(Event.builder().id(1L).role(EventItemRole.CREACION_ITEM).build()));
        when(items.findActiveByIdForUpdate(2L)).thenReturn(Optional.of(item));
        when(eventItems.findByEventId(1L)).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () -> service.create(new EventItemRequest(
                1L, 2L, "Caja", new BigDecimal("0.5"), null, false, null,
                new TransformationOutputRequest("Nuevo", BigDecimal.ONE, null, null))));
        assertThrows(IllegalArgumentException.class, () -> service.create(new EventItemRequest(
                1L, 2L, "Caja", BigDecimal.ONE, null, false, null,
                new TransformationOutputRequest("Nuevo", new BigDecimal("0.5"), null, null))));
        verify(items, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void updatesExpirationOnlyWhenProvided() {
        var eventRepository = mock(EventRepository.class);
        var itemRepository = mock(ItemRepository.class);
        var eventItemRepository = mock(EventItemRepository.class);
        var locationRepository = mock(LocationRepository.class);
        var service = new EventItemService(eventItemRepository, eventRepository, itemRepository, locationRepository);
        var event = Event.builder().id(1L).role(EventItemRole.TRANSFORMACION).build();
        var originalDate = LocalDate.of(2026, 12, 1);
        var originalLocation = Location.builder().id(4).name("Deposito").type("INTERNA").build();
        var item = Item.builder().id(2L).product(Product.builder().baseUnit(BaseUnit.KG).build()).currentQuantity(new BigDecimal("10"))
                .expirationDate(originalDate).location(originalLocation).build();
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(itemRepository.findActiveByIdForUpdate(2L)).thenReturn(Optional.of(item));
        when(eventItemRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ONE, null, false, null, null));
        assertEquals(originalDate, item.getExpirationDate());
        assertEquals(originalLocation, item.getLocation());

        var updatedDate = LocalDate.of(2026, 12, 10);
        service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ONE, updatedDate, false, null, null));
        assertEquals(updatedDate, item.getExpirationDate());
    }

    @Test
    void updatesOrClearsLocationOnlyWhenRequested() {
        var eventRepository = mock(EventRepository.class);
        var itemRepository = mock(ItemRepository.class);
        var eventItemRepository = mock(EventItemRepository.class);
        var locationRepository = mock(LocationRepository.class);
        var service = new EventItemService(eventItemRepository, eventRepository, itemRepository, locationRepository);
        var event = Event.builder().id(1L).role(EventItemRole.CAMBIO_UBICACION).build();
        var originalLocation = Location.builder().id(4).name("Deposito").type("INTERNA").build();
        var targetLocation = Location.builder().id(5).name("Cocina").type("INTERNA").build();
        var item = Item.builder().id(2L).name("Tomate").product(Product.builder().baseUnit(BaseUnit.KG).build()).currentQuantity(new BigDecimal("10"))
                .location(originalLocation).build();
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(itemRepository.findActiveByIdForUpdate(2L)).thenReturn(Optional.of(item));
        when(locationRepository.findById(5)).thenReturn(Optional.of(targetLocation));
        when(eventItemRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var moved = service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ZERO, null, true, 5, null));
        assertEquals(targetLocation, item.getLocation());
        assertEquals(new BigDecimal("10"), item.getCurrentQuantity());
        assertEquals(4, moved.locationBeforeId());
        assertEquals("Deposito", moved.locationBeforeName());
        assertEquals(5, moved.locationAfterId());
        assertEquals("Cocina", moved.locationAfterName());

        var cleared = service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ZERO, null, true, null, null));
        assertNull(item.getLocation());
        assertEquals(5, cleared.locationBeforeId());
        assertEquals("Cocina", cleared.locationBeforeName());
        assertNull(cleared.locationAfterId());
        assertNull(cleared.locationAfterName());

        var assigned = service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ZERO, null, true, 5, null));
        assertNull(assigned.locationBeforeId());
        assertNull(assigned.locationBeforeName());
        assertEquals(5, assigned.locationAfterId());
        assertEquals("Cocina", assigned.locationAfterName());
        targetLocation.setName("Renamed");
        var captured = ArgumentCaptor.forClass(EventItem.class);
        verify(eventItemRepository, times(3)).save(captured.capture());
        var detail = ItemDetailResponse.EventDetail.fromEntity(captured.getAllValues().get(0));
        assertEquals(4, detail.locationBeforeId());
        assertEquals("Deposito", detail.locationBeforeName());
        assertEquals(5, detail.locationAfterId());
        assertEquals("Cocina", detail.locationAfterName());
    }

    @Test
    void legacyEventsExposeNullLocationSnapshots() {
        var eventItem = EventItem.builder()
                .item(Item.builder().location(Location.builder().id(7).name("Current").build()).build())
                .build();
        var response = com.tatu.traceability.eventitem.dto.EventItemResponse.fromEntity(eventItem);
        var detail = ItemDetailResponse.EventDetail.fromEntity(eventItem);
        assertNull(response.locationBeforeId());
        assertNull(response.locationBeforeName());
        assertNull(response.locationAfterId());
        assertNull(response.locationAfterName());
        assertNull(detail.locationBeforeId());
        assertNull(detail.locationBeforeName());
        assertNull(detail.locationAfterId());
        assertNull(detail.locationAfterName());
    }

    @Test
    void creationEventAlsoRecordsLocationChanges() {
        var events = mock(EventRepository.class);
        var items = mock(ItemRepository.class);
        var eventItems = mock(EventItemRepository.class);
        var locations = mock(LocationRepository.class);
        var service = new EventItemService(eventItems, events, items, locations);
        var oldLocation = Location.builder().id(1).name("Before").build();
        var newLocation = Location.builder().id(2).name("After").build();
        var item = Item.builder().id(2L).name("Item").currentQuantity(BigDecimal.ONE)
                .product(Product.builder().baseUnit(BaseUnit.KG).build()).location(oldLocation).build();
        when(events.findById(1L)).thenReturn(Optional.of(Event.builder().id(1L).role(EventItemRole.CREACION).build()));
        when(items.findActiveByIdForUpdate(2L)).thenReturn(Optional.of(item));
        when(locations.findById(2)).thenReturn(Optional.of(newLocation));
        when(eventItems.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(new EventItemRequest(1L, 2L, "Item", BigDecimal.ONE, null, true, 2, null));
        assertEquals(1, result.locationBeforeId());
        assertEquals("Before", result.locationBeforeName());
        assertEquals(2, result.locationAfterId());
        assertEquals("After", result.locationAfterName());
    }

    @Test
    void locationChangeEventsRequireZeroQuantityAndAChangedLocation() {
        var eventRepository = mock(EventRepository.class);
        var itemRepository = mock(ItemRepository.class);
        var eventItemRepository = mock(EventItemRepository.class);
        var locationRepository = mock(LocationRepository.class);
        var service = new EventItemService(eventItemRepository, eventRepository, itemRepository, locationRepository);
        var event = Event.builder().id(1L).role(EventItemRole.CAMBIO_UBICACION).build();
        var currentLocation = Location.builder().id(4).name("Deposito").type("INTERNA").build();
        var targetLocation = Location.builder().id(5).name("Cocina").type("INTERNA").build();
        var item = Item.builder().id(2L).name("Tomate").product(Product.builder().baseUnit(BaseUnit.KG).build()).currentQuantity(new BigDecimal("10"))
                .location(currentLocation).build();
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(itemRepository.findActiveByIdForUpdate(2L)).thenReturn(Optional.of(item));
        when(locationRepository.findById(4)).thenReturn(Optional.of(currentLocation));
        when(locationRepository.findById(5)).thenReturn(Optional.of(targetLocation));
        when(eventItemRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        event.setRole(EventItemRole.CONSUMO);
        assertThrows(IllegalArgumentException.class, () ->
                service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ZERO, null, true, 5, null)));
        event.setRole(EventItemRole.CAMBIO_UBICACION);
        assertThrows(IllegalArgumentException.class, () ->
                service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ONE, null, true, 5, null)));
        assertThrows(IllegalArgumentException.class, () ->
                service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ZERO, null, false, null, null)));
        assertThrows(IllegalArgumentException.class, () ->
                service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ZERO, null, true, 4, null)));

        var updatedExpiration = LocalDate.of(2026, 12, 10);
        service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ZERO, updatedExpiration, true, 5, null));
        assertEquals(targetLocation, item.getLocation());
        assertEquals(new BigDecimal("10"), item.getCurrentQuantity());
        assertEquals(updatedExpiration, item.getExpirationDate());

        assertThrows(IllegalArgumentException.class, () ->
                service.create(new EventItemRequest(1L, 2L, "Tomate modificado", BigDecimal.ZERO, null, true, 4, null)));
    }

    @Test
    void locationChangeEventCannotAssociateAnotherItem() {
        var eventRepository = mock(EventRepository.class);
        var itemRepository = mock(ItemRepository.class);
        var eventItemRepository = mock(EventItemRepository.class);
        var locationRepository = mock(LocationRepository.class);
        var service = new EventItemService(eventItemRepository, eventRepository, itemRepository, locationRepository);
        var event = Event.builder().id(1L).role(EventItemRole.CAMBIO_UBICACION).build();
        var item = Item.builder().id(2L).product(Product.builder().baseUnit(BaseUnit.KG).build()).name("Tomate").currentQuantity(new BigDecimal("10"))
                .location(Location.builder().id(4).name("Deposito").type("INTERNA").build()).build();
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(itemRepository.findActiveByIdForUpdate(2L)).thenReturn(Optional.of(item));
        when(eventItemRepository.findByEventId(1L)).thenReturn(List.of(mock(EventItem.class)));

        assertThrows(IllegalArgumentException.class, () ->
                service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ZERO, null, true, 5, null)));
        verify(itemRepository, org.mockito.Mockito.never()).save(any());
        verify(eventItemRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void consumptionDiscardAndAdjustmentsCannotChangeNameExpirationOrLocation() {
        var eventRepository = mock(EventRepository.class);
        var itemRepository = mock(ItemRepository.class);
        var eventItemRepository = mock(EventItemRepository.class);
        var locationRepository = mock(LocationRepository.class);
        var service = new EventItemService(eventItemRepository, eventRepository, itemRepository, locationRepository);
        var event = Event.builder().id(1L).role(EventItemRole.CONSUMO).build();
        var item = Item.builder().id(2L).product(Product.builder().baseUnit(BaseUnit.KG).build()).name("Tomate").currentQuantity(new BigDecimal("10"))
                .expirationDate(LocalDate.of(2026, 12, 1)).build();
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(itemRepository.findActiveByIdForUpdate(2L)).thenReturn(Optional.of(item));

        for (EventItemRole role : List.of(
                EventItemRole.CONSUMO,
                EventItemRole.DESCARTE,
                EventItemRole.AJUSTE_POSITIVO,
                EventItemRole.AJUSTE_NEGATIVO
        )) {
            event.setRole(role);
            assertThrows(IllegalArgumentException.class, () ->
                    service.create(new EventItemRequest(1L, 2L, "Tomate modificado", BigDecimal.ONE, null, false, null, null)));
            assertThrows(IllegalArgumentException.class, () ->
                    service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ONE, LocalDate.of(2026, 12, 10), false, null, null)));
            assertThrows(IllegalArgumentException.class, () ->
                    service.create(new EventItemRequest(1L, 2L, "Tomate", BigDecimal.ONE, null, true, 5, null)));
        }

        assertEquals(new BigDecimal("10"), item.getCurrentQuantity());
        assertEquals("Tomate", item.getName());
        assertEquals(LocalDate.of(2026, 12, 1), item.getExpirationDate());
        verify(itemRepository, org.mockito.Mockito.never()).save(any());
        verify(eventItemRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void transformationUpdatesNameAndExpirationButCannotChangeLocationOrCreateItem() {
        var eventRepository = mock(EventRepository.class);
        var itemRepository = mock(ItemRepository.class);
        var eventItemRepository = mock(EventItemRepository.class);
        var locationRepository = mock(LocationRepository.class);
        var service = new EventItemService(eventItemRepository, eventRepository, itemRepository, locationRepository);
        var event = Event.builder().id(1L).role(EventItemRole.TRANSFORMACION).build();
        var location = Location.builder().id(4).name("Cocina").type("INTERNA").build();
        var input = Item.builder().id(2L).product(Product.builder().baseUnit(BaseUnit.KG).build()).name("Tomate enlatado").currentQuantity(new BigDecimal("1.000"))
                .expirationDate(LocalDate.of(2026, 12, 1)).location(location).build();
        var updatedExpiration = LocalDate.of(2027, 1, 15);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(itemRepository.findActiveByIdForUpdate(2L)).thenReturn(Optional.of(input));
        when(itemRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(eventItemRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(new EventItemRequest(
                1L,
                2L,
                "Tomate transformado",
                new BigDecimal("0.500"),
                updatedExpiration,
                false,
                null,
                null
        ));

        assertEquals(new BigDecimal("0.500"), input.getCurrentQuantity());
        assertEquals("Tomate transformado", input.getName());
        assertEquals(updatedExpiration, input.getExpirationDate());
        assertSame(location, input.getLocation());
        verify(itemRepository).save(input);
        verify(eventItemRepository).save(any());

        assertThrows(IllegalArgumentException.class, () -> service.create(new EventItemRequest(
                1L,
                2L,
                "Tomate transformado",
                new BigDecimal("0.100"),
                null,
                true,
                5,
                null
        )));
        assertThrows(IllegalArgumentException.class, () -> service.create(new EventItemRequest(
                1L,
                2L,
                "Tomate transformado",
                new BigDecimal("0.100"),
                null,
                false,
                null,
                new TransformationOutputRequest("Fermento", new BigDecimal("0.100"), null, null)
        )));
        verify(itemRepository, times(1)).save(any());
    }

    @Test
    void createsOutputForItemCreationEventAndConsumesItsSource() {
        var eventRepository = mock(EventRepository.class);
        var itemRepository = mock(ItemRepository.class);
        var eventItemRepository = mock(EventItemRepository.class);
        var locationRepository = mock(LocationRepository.class);
        var service = new EventItemService(eventItemRepository, eventRepository, itemRepository, locationRepository);
        var event = Event.builder().id(1L).role(EventItemRole.CREACION_ITEM).build();
        var input = Item.builder().id(2L).name("Tomate enlatado").currentQuantity(BigDecimal.ONE)
                .product(Product.builder().baseUnit(BaseUnit.KG).build()).batch(mock(Batch.class)).build();
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(itemRepository.findActiveByIdForUpdate(2L)).thenReturn(Optional.of(input));
        when(itemRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(eventItemRepository.findByEventId(1L)).thenReturn(List.of());
        when(eventItemRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var location = Location.builder().id(5).name("Cocina").build();
        when(locationRepository.findById(5)).thenReturn(Optional.of(location));

        service.create(new EventItemRequest(
                1L,
                2L,
                "Tomate enlatado",
                new BigDecimal("0.500"),
                null,
                false,
                null,
                new TransformationOutputRequest("Fermento", new BigDecimal("0.400"), null, 5)
        ));

        assertEquals(new BigDecimal("0.500"), input.getCurrentQuantity());
        ArgumentCaptor<Item> itemsCaptor = ArgumentCaptor.forClass(Item.class);
        verify(itemRepository, times(2)).save(itemsCaptor.capture());
        Item output = itemsCaptor.getAllValues().get(1);
        assertEquals("Fermento", output.getName());
        assertSame(input.getProduct(), output.getProduct());
        assertSame(input.getBatch(), output.getBatch());
        assertEquals(new BigDecimal("0.400"), output.getCurrentQuantity());
        var capturedEvents = ArgumentCaptor.forClass(EventItem.class);
        verify(eventItemRepository, times(2)).save(capturedEvents.capture());
        var outputEvent = capturedEvents.getAllValues().get(1);
        assertNull(outputEvent.getLocationBeforeId());
        assertNull(outputEvent.getLocationBeforeName());
        assertEquals(5, outputEvent.getLocationAfterId());
        assertEquals("Cocina", outputEvent.getLocationAfterName());
    }

    @Test
    void itemCreationAllowsAdditionalSourcesWithoutCreatingMoreOutputs() {
        var eventRepository = mock(EventRepository.class);
        var itemRepository = mock(ItemRepository.class);
        var eventItemRepository = mock(EventItemRepository.class);
        var locationRepository = mock(LocationRepository.class);
        var service = new EventItemService(eventItemRepository, eventRepository, itemRepository, locationRepository);
        var event = Event.builder().id(1L).role(EventItemRole.CREACION_ITEM).build();
        var input = Item.builder().id(3L).name("Tomate adicional").currentQuantity(BigDecimal.ONE)
                .product(Product.builder().baseUnit(BaseUnit.KG).build()).batch(mock(Batch.class)).build();
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(itemRepository.findActiveByIdForUpdate(3L)).thenReturn(Optional.of(input));
        when(eventItemRepository.findByEventId(1L)).thenReturn(List.of(mock(EventItem.class)));
        when(itemRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(eventItemRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(new EventItemRequest(
                1L,
                3L,
                "Tomate adicional",
                new BigDecimal("0.250"),
                null,
                false,
                null,
                null
        ));

        assertEquals(new BigDecimal("0.750"), input.getCurrentQuantity());
        verify(itemRepository).save(input);
        verify(itemRepository, times(1)).save(any());
        verify(eventItemRepository).save(any());
    }
}
