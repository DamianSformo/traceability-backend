package com.tatu.traceability.item;

import com.tatu.traceability.batch.Batch;
import com.tatu.traceability.batch.BatchRepository;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.event.Event;
import com.tatu.traceability.event.EventRepository;
import com.tatu.traceability.eventitem.EventItem;
import com.tatu.traceability.eventitem.EventItemRepository;
import com.tatu.traceability.eventitem.EventItemRole;
import com.tatu.traceability.location.Location;
import com.tatu.traceability.location.LocationRepository;
import com.tatu.traceability.product.BaseUnit;
import com.tatu.traceability.product.Product;
import com.tatu.traceability.product.ProductRepository;
import com.tatu.traceability.item.dto.ItemRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ItemServiceTest {
    @Test
    void rejectsCreatingAnItemWithoutABatch() {
        var items = mock(ItemRepository.class);
        var service = new ItemService(items, mock(ProductRepository.class), mock(BatchRepository.class),
                mock(LocationRepository.class), mock(EventRepository.class), mock(EventItemRepository.class));
        var request = new ItemRequest("Item", 1, null, BigDecimal.ONE, BigDecimal.ONE, null, LocalDateTime.now(), null);

        var error = assertThrows(IllegalArgumentException.class, () -> service.create(request));

        assertEquals("A batch is required to create an item", error.getMessage());
        verify(items, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void recordsHistoryAndPreventsReassigningAnItem() {
        var items = mock(ItemRepository.class);
        var products = mock(ProductRepository.class);
        var batches = mock(BatchRepository.class);
        var service = new ItemService(items, products, batches, mock(LocationRepository.class),
                mock(EventRepository.class), mock(EventItemRepository.class));
        var first = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        var second = Product.builder().id(2).baseUnit(BaseUnit.KG).build();
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(first));
        when(products.findByIdForUpdate(2)).thenReturn(Optional.of(second));
        when(batches.findActiveByIdForUpdate(2)).thenReturn(Optional.of(
                Batch.builder().id(2).product(first).originalQuantity(BigDecimal.TEN).build()));
        when(items.save(any(Item.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var now = LocalDateTime.now();
        service.create(new ItemRequest("Item", 1, 2, BigDecimal.ONE, BigDecimal.ONE, null, now, null));
        when(items.findActiveByIdForUpdate(3L)).thenReturn(Optional.of(Item.builder()
                .product(first).initialQuantity(BigDecimal.ONE).currentQuantity(BigDecimal.ONE).build()));
        assertThrows(ResourceConflictException.class,
                () -> service.update(3L, new ItemRequest("Item", 2, null, BigDecimal.ONE, BigDecimal.ONE, null, now, null)));
        assertTrue(first.isInventoryHistory());
        assertFalse(second.isInventoryHistory());
    }

    @Test
    void rejectsFractionalGramsWhenCreatingAnItem() {
        var items = mock(ItemRepository.class);
        var products = mock(ProductRepository.class);
        var service = new ItemService(items, products, mock(BatchRepository.class), mock(LocationRepository.class),
                mock(EventRepository.class), mock(EventItemRepository.class));
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(Product.builder().id(1).baseUnit(BaseUnit.G).build()));
        var request = new ItemRequest("Harina", 1, 2, new BigDecimal("0.5"), new BigDecimal("0.5"),
                null, LocalDateTime.now(), null);
        assertThrows(IllegalArgumentException.class, () -> service.create(request));
        verify(items, org.mockito.Mockito.never()).save(any());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = 4)
    void createsCreationEventWhenItemIsCreatedFromBatch(Integer locationId) {
        var itemRepository = mock(ItemRepository.class);
        var productRepository = mock(ProductRepository.class);
        var batchRepository = mock(BatchRepository.class);
        var locationRepository = mock(LocationRepository.class);
        var eventRepository = mock(EventRepository.class);
        var eventItemRepository = mock(EventItemRepository.class);
        var service = new ItemService(itemRepository, productRepository, batchRepository,
                locationRepository, eventRepository, eventItemRepository);
        var product = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        var batch = Batch.builder().id(2).product(product).originalQuantity(new BigDecimal("10")).build();
        var createdDate = LocalDateTime.of(2026, 12, 13, 18, 0);
        var quantity = new BigDecimal("8");

        when(productRepository.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        when(batchRepository.findActiveByIdForUpdate(2)).thenReturn(Optional.of(batch));
        if (locationId != null) {
            when(locationRepository.findById(locationId)).thenReturn(Optional.of(
                    Location.builder().id(locationId).name("Warehouse").build()));
        }
        when(itemRepository.save(any(Item.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(eventItemRepository.save(any(EventItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(new ItemRequest("Tomate", 1, 2, quantity, quantity, locationId, createdDate, null));
        assertTrue(product.isInventoryHistory());

        ArgumentCaptor<Item> itemCaptor = ArgumentCaptor.forClass(Item.class);
        verify(itemRepository).save(itemCaptor.capture());
        assertEquals(quantity, itemCaptor.getValue().getBatchAllocationQuantity());

        ArgumentCaptor<Event> eventCaptor = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository).save(eventCaptor.capture());
        assertEquals(EventItemRole.CREACION, eventCaptor.getValue().getRole());
        assertEquals(createdDate, eventCaptor.getValue().getEventDate());

        ArgumentCaptor<EventItem> eventItemCaptor = ArgumentCaptor.forClass(EventItem.class);
        verify(eventItemRepository).save(eventItemCaptor.capture());
        assertEquals(quantity, eventItemCaptor.getValue().getQuantity());
        assertEquals(BigDecimal.ZERO, eventItemCaptor.getValue().getQuantityBefore());
        assertEquals(quantity, eventItemCaptor.getValue().getQuantityAfter());
        assertNull(eventItemCaptor.getValue().getLocationBeforeId());
        assertNull(eventItemCaptor.getValue().getLocationBeforeName());
        assertEquals(locationId, eventItemCaptor.getValue().getLocationAfterId());
        assertEquals(locationId == null ? null : "Warehouse", eventItemCaptor.getValue().getLocationAfterName());
    }

    @Test
    void doesNotCountDeactivatedItemsTowardBatchAvailability() {
        var items = mock(ItemRepository.class);
        var products = mock(ProductRepository.class);
        var batches = mock(BatchRepository.class);
        var service = new ItemService(items, products, batches, mock(LocationRepository.class),
                mock(EventRepository.class), mock(EventItemRepository.class));
        var product = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        var batch = Batch.builder().id(2).product(product).originalQuantity(new BigDecimal("10")).build();
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        when(batches.findActiveByIdForUpdate(2)).thenReturn(Optional.of(batch));
        when(items.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(items.findByBatchIdForUpdate(2)).thenReturn(List.of(
                Item.builder().active(false).batchAllocationQuantity(new BigDecimal("7")).build(),
                Item.builder().initialQuantity(new BigDecimal("5")).build()));
        var request = new ItemRequest("Tomate", 1, 2, new BigDecimal("3.001"), new BigDecimal("3.001"),
                null, LocalDateTime.now(), null);

        service.create(request);

        verify(items).save(any());
    }

    @Test
    void preventsChangingAReservedItemsBatchOrInitialQuantity() {
        var items = mock(ItemRepository.class);
        var products = mock(ProductRepository.class);
        var service = new ItemService(items, products, mock(BatchRepository.class),
                mock(LocationRepository.class), mock(EventRepository.class), mock(EventItemRepository.class));
        var product = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        var batch = Batch.builder().id(2).product(product).build();
        when(items.findActiveByIdForUpdate(3L)).thenReturn(Optional.of(Item.builder()
                .product(product).batch(batch).initialQuantity(new BigDecimal("7")).build()));
        assertThrows(ResourceConflictException.class, () -> service.update(3L,
                new ItemRequest("Tomate", 1, 2, new BigDecimal("6"), new BigDecimal("6"), null, LocalDateTime.now(), null)));
        assertThrows(ResourceConflictException.class, () -> service.update(3L,
                new ItemRequest("Tomate", 1, null, new BigDecimal("7"), new BigDecimal("7"), null, LocalDateTime.now(), null)));
        verify(items, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void preventsDirectQuantityAndLocationChanges() {
        var items = mock(ItemRepository.class);
        var products = mock(ProductRepository.class);
        var service = new ItemService(items, products, mock(BatchRepository.class),
                mock(LocationRepository.class), mock(EventRepository.class), mock(EventItemRepository.class));
        var product = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        var now = LocalDateTime.now();
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        when(items.findActiveByIdForUpdate(3L)).thenReturn(Optional.of(Item.builder()
                .product(product).initialQuantity(BigDecimal.TEN).currentQuantity(BigDecimal.TEN).build()));

        assertThrows(ResourceConflictException.class, () -> service.update(3L,
                new ItemRequest("Item", 1, null, BigDecimal.TEN, BigDecimal.ONE, null, now, null)));
        assertThrows(ResourceConflictException.class, () -> service.update(3L,
                new ItemRequest("Item", 1, null, BigDecimal.ONE, BigDecimal.TEN, null, now, null)));
        assertThrows(ResourceConflictException.class, () -> service.update(3L,
                new ItemRequest("Item", 1, null, BigDecimal.TEN, BigDecimal.TEN, 4, now, null)));
        verify(items, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void allowsMetadataUpdatesWithEquivalentQuantityScales() {
        var items = mock(ItemRepository.class);
        var products = mock(ProductRepository.class);
        var service = new ItemService(items, products, mock(BatchRepository.class),
                mock(LocationRepository.class), mock(EventRepository.class), mock(EventItemRepository.class));
        var product = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        var item = Item.builder().product(product).initialQuantity(new BigDecimal("10.000"))
                .currentQuantity(new BigDecimal("10.000")).build();
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        when(items.findActiveByIdForUpdate(3L)).thenReturn(Optional.of(item));
        when(items.save(any(Item.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.update(3L, new ItemRequest("New name", 1, null, BigDecimal.TEN, BigDecimal.TEN,
                null, LocalDateTime.now(), null));
        assertEquals("New name", item.getName());
        verify(items).save(item);
    }

    @Test
    void deactivatesItemWithStockWithoutChangingItsQuantity() {
        var items = mock(ItemRepository.class);
        var service = new ItemService(items, mock(ProductRepository.class), mock(BatchRepository.class),
                mock(LocationRepository.class), mock(EventRepository.class), mock(EventItemRepository.class));
        var quantity = new BigDecimal("1.250");
        var item = Item.builder().id(3L).currentQuantity(quantity).build();
        when(items.findActiveByIdForUpdate(3L)).thenReturn(Optional.of(item));

        service.delete(3L);

        assertFalse(item.getActive());
        assertEquals(quantity, item.getCurrentQuantity());
        verify(items).save(item);
    }
}
