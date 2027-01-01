package com.tatu.traceability.batch;

import com.tatu.traceability.batch.dto.BatchRequest;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.item.Item;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.batch.dto.BatchResponse;
import com.tatu.traceability.batch.dto.BatchLiteResponse;
import com.tatu.traceability.product.BaseUnit;
import com.tatu.traceability.product.Product;
import com.tatu.traceability.product.ProductRepository;
import com.tatu.traceability.supplier.SupplierRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BatchQuantityTest {
    @Test
    void rejectsPricesWithMoreThanTwoDecimalsOnCreateAndUpdate() {
        var batches = mock(BatchRepository.class);
        var products = mock(ProductRepository.class);
        var service = new BatchService(batches, products, mock(SupplierRepository.class), mock(ItemRepository.class));
        for (String price : List.of("12.345", "12.500", "0.001")) {
            var request = new BatchRequest(1, LocalDate.now(), BigDecimal.ONE, null, new BigDecimal(price), null);
            assertThrows(IllegalArgumentException.class, () -> service.create(request));
            assertThrows(IllegalArgumentException.class, () -> service.update(2, request));
        }
        verify(batches, never()).save(any());
    }

    @Test
    void acceptsOptionalAndTwoDecimalPricesOnCreateAndUpdate() {
        var batches = mock(BatchRepository.class);
        var products = mock(ProductRepository.class);
        var service = new BatchService(batches, products, mock(SupplierRepository.class), mock(ItemRepository.class));
        var product = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        var batch = Batch.builder().id(2).product(product).originalQuantity(BigDecimal.ONE).build();
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        when(batches.findActiveByIdForUpdate(2)).thenReturn(Optional.of(batch));
        when(batches.save(any(Batch.class))).thenAnswer(invocation -> invocation.getArgument(0));
        for (BigDecimal price : java.util.Arrays.asList(null, BigDecimal.ZERO, new BigDecimal("0.29"), new BigDecimal("1234.50"))) {
            var request = new BatchRequest(1, LocalDate.now(), BigDecimal.ONE, null, price, null);
            assertEquals(price, service.create(request).price());
            assertEquals(price, service.update(2, request).price());
        }
    }

    @Test
    void recordsHistoryWhenCreatingOrReassigningABatch() {
        var batches = mock(BatchRepository.class);
        var products = mock(ProductRepository.class);
        var service = new BatchService(batches, products, mock(SupplierRepository.class), mock(ItemRepository.class));
        var first = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        var second = Product.builder().id(2).baseUnit(BaseUnit.KG).build();
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(first));
        when(products.findByIdForUpdate(2)).thenReturn(Optional.of(second));
        when(batches.save(any(Batch.class))).thenAnswer(invocation -> invocation.getArgument(0));
        service.create(new BatchRequest(1, LocalDate.now(), BigDecimal.TEN, null, null, null));
        var batch = Batch.builder().id(3).product(first).originalQuantity(BigDecimal.TEN).build();
        when(batches.findActiveByIdForUpdate(3)).thenReturn(Optional.of(batch));
        service.update(3, new BatchRequest(2, LocalDate.now(), BigDecimal.TEN, null, null, null));
        assertTrue(first.isInventoryHistory());
        assertTrue(second.isInventoryHistory());
    }

    @Test
    void rejectsFractionalUnitQuantityOnCreateAndUpdate() {
        var batches = mock(BatchRepository.class);
        var products = mock(ProductRepository.class);
        var service = new BatchService(batches, products, mock(SupplierRepository.class), mock(ItemRepository.class));
        var product = Product.builder().id(1).baseUnit(BaseUnit.UNIT).build();
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        when(batches.findActiveByIdForUpdate(2)).thenReturn(Optional.of(Batch.builder().id(2).product(product).build()));
        var request = new BatchRequest(1, LocalDate.now(), new BigDecimal("1.5"), null, null, null);

        assertThrows(IllegalArgumentException.class, () -> service.create(request));
        assertThrows(IllegalArgumentException.class, () -> service.update(2, request));
        verify(batches, never()).save(any());
    }

    @Test
    void rejectsExcessPrecisionOnCreateAndUpdate() {
        var batches = mock(BatchRepository.class);
        var products = mock(ProductRepository.class);
        var service = new BatchService(batches, products, mock(SupplierRepository.class), mock(ItemRepository.class));
        var product = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        when(batches.findActiveByIdForUpdate(2)).thenReturn(Optional.of(Batch.builder().id(2).product(product).build()));
        var request = new BatchRequest(1, LocalDate.now(), new BigDecimal("1.2345"), null, null, null);

        assertThrows(IllegalArgumentException.class, () -> service.create(request));
        assertThrows(IllegalArgumentException.class, () -> service.update(2, request));
        verify(batches, never()).save(any());
    }

    @Test
    void releasesInactiveAllocationsButKeepsFullyConsumedActiveAllocations() {
        var product = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        var batch = Batch.builder().id(2).product(product).originalQuantity(new BigDecimal("10")).build();
        var deletedItem = Item.builder().active(false).batchAllocationQuantity(new BigDecimal("6")).build();
        var consumedItem = Item.builder().active(true).currentQuantity(BigDecimal.ZERO)
                .batchAllocationQuantity(new BigDecimal("6")).build();
        var activeItem = Item.builder().active(true).batchAllocationQuantity(new BigDecimal("4")).build();

        assertEquals(0, BatchAllocation.remaining(batch, List.of(deletedItem)).compareTo(new BigDecimal("10")));
        assertEquals(0, BatchAllocation.remaining(batch, List.of(consumedItem)).compareTo(new BigDecimal("4")));
        assertEquals(0, BatchAllocation.remaining(batch, List.of(deletedItem, activeItem)).compareTo(new BigDecimal("6")));
        var response = BatchLiteResponse.fromEntity(batch, 1, List.of(deletedItem));
        assertEquals(0, response.activeItemsCount());
        assertFalse(response.fullyAllocated());
    }

    @Test
    void refusesAnyBatchUpdateAfterAnItemHasBeenCreated() {
        var batches = mock(BatchRepository.class);
        var products = mock(ProductRepository.class);
        var items = mock(ItemRepository.class);
        var service = new BatchService(batches, products, mock(SupplierRepository.class), items);
        var product = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        var other = Product.builder().id(3).baseUnit(BaseUnit.KG).build();
        when(batches.findActiveByIdForUpdate(2)).thenReturn(Optional.of(
                Batch.builder().id(2).product(product).originalQuantity(new BigDecimal("10")).build()));
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        when(products.findByIdForUpdate(3)).thenReturn(Optional.of(other));
        when(items.findByBatchIdForUpdate(2)).thenReturn(List.of(
                Item.builder().active(false).batchAllocationQuantity(new BigDecimal("7")).build()));
        assertThrows(ResourceConflictException.class, () -> service.update(2,
                new BatchRequest(1, LocalDate.now(), new BigDecimal("6"), null, null, null)));
        assertThrows(ResourceConflictException.class, () -> service.update(2,
                new BatchRequest(3, LocalDate.now(), new BigDecimal("10"), null, null, null)));
        assertThrows(ResourceConflictException.class, () -> service.update(2,
                new BatchRequest(1, LocalDate.now(), new BigDecimal("10"), null, new BigDecimal("20"), null)));
        verify(batches, never()).save(any());
    }

    @Test
    void allowsUpdatingABatchWithNoItems() {
        var batches = mock(BatchRepository.class);
        var products = mock(ProductRepository.class);
        var items = mock(ItemRepository.class);
        var service = new BatchService(batches, products, mock(SupplierRepository.class), items);
        var product = Product.builder().id(1).baseUnit(BaseUnit.KG).build();
        var batch = Batch.builder().id(2).product(product).originalQuantity(new BigDecimal("10")).build();
        when(batches.findActiveByIdForUpdate(2)).thenReturn(Optional.of(batch));
        when(products.findByIdForUpdate(1)).thenReturn(Optional.of(product));
        when(batches.save(any(Batch.class))).thenAnswer(invocation -> invocation.getArgument(0));
        service.update(2, new BatchRequest(1, LocalDate.now(), new BigDecimal("12"), null, null, null));
        assertEquals(0, batch.getOriginalQuantity().compareTo(new BigDecimal("12")));
        assertTrue(product.isInventoryHistory());
        verify(batches).save(batch);
    }

    @Test
    void deletingAnEmptyBatchDeactivatesAllOfItsItems() {
        var batches = mock(BatchRepository.class);
        var items = mock(ItemRepository.class);
        var service = new BatchService(batches, mock(ProductRepository.class), mock(SupplierRepository.class), items);
        var batch = Batch.builder().id(2).build();
        var directItem = Item.builder().active(true).currentQuantity(BigDecimal.ZERO).build();
        var derivedItem = Item.builder().active(true).currentQuantity(BigDecimal.ZERO).build();
        var deletedItem = Item.builder().active(false).build();
        var associated = List.of(directItem, derivedItem, deletedItem);
        when(batches.findActiveByIdForUpdate(2)).thenReturn(Optional.of(batch));
        when(items.findByBatchIdForUpdate(2)).thenReturn(associated);
        service.delete(2);
        assertFalse(batch.getActive());
        associated.forEach(item -> assertFalse(item.getActive()));
        verify(items).saveAll(associated);
        verify(items, never()).delete(any());
        verify(batches).save(batch);
    }

    @Test
    void refusesToDeactivateABatchWithActiveStock() {
        var batches = mock(BatchRepository.class);
        var items = mock(ItemRepository.class);
        var service = new BatchService(batches, mock(ProductRepository.class), mock(SupplierRepository.class), items);
        var batch = Batch.builder().id(2).active(true).build();
        var item = Item.builder().active(true).currentQuantity(BigDecimal.ONE).build();
        when(batches.findActiveByIdForUpdate(2)).thenReturn(Optional.of(batch));
        when(items.findByBatchIdForUpdate(2)).thenReturn(List.of(item));

        assertThrows(ResourceConflictException.class, () -> service.delete(2));
        assertTrue(batch.getActive());
        assertTrue(item.getActive());
        verify(items, never()).saveAll(any());
        verify(batches, never()).save(any());
    }
}
