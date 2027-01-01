package com.tatu.traceability.integration;

import com.tatu.traceability.batch.Batch;
import com.tatu.traceability.batch.BatchRepository;
import com.tatu.traceability.batch.BatchService;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.event.AtomicEventService;
import com.tatu.traceability.event.dto.AtomicEventItemRequest;
import com.tatu.traceability.event.dto.AtomicEventRequest;
import com.tatu.traceability.eventitem.EventItemRepository;
import com.tatu.traceability.eventitem.EventItemRole;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.item.ItemService;
import com.tatu.traceability.item.dto.ItemRequest;
import com.tatu.traceability.product.BaseUnit;
import com.tatu.traceability.product.Product;
import com.tatu.traceability.product.ProductRepository;
import com.tatu.traceability.product.ProductService;
import com.tatu.traceability.product.dto.ProductRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "app.seed-data=false")
class BatchAllocationIntegrationTest extends com.tatu.traceability.AuthTestProperties {
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired ProductRepository products;
    @Autowired ProductService productService;
    @Autowired BatchRepository batches;
    @Autowired ItemRepository items;
    @Autowired ItemService itemService;
    @Autowired BatchService batchService;
    @Autowired EventItemRepository eventItems;
    @Autowired AtomicEventService atomicEvents;

    private void removeStock(long itemId, String name, BigDecimal quantity) {
        atomicEvents.create(new AtomicEventRequest(UUID.randomUUID(), EventItemRole.AJUSTE_NEGATIVO,
                LocalDateTime.now(), "Stock correction", List.of(
                new AtomicEventItemRequest(itemId, name, quantity, null, false, null, null))));
    }

    @Test
    void preventsItemReassignmentAndDeactivatesStockedItemsWithoutChangingStock() {
        var first = products.saveAndFlush(Product.builder()
                .name("History first").baseUnit(BaseUnit.G).active(true).suppliers(Set.of()).build());
        var second = products.saveAndFlush(Product.builder()
                .name("History second").baseUnit(BaseUnit.G).active(true).suppliers(Set.of()).build());
        var batch = batches.saveAndFlush(Batch.builder()
                .product(first).intakeDate(LocalDate.now()).originalQuantity(BigDecimal.ONE).build());
        var now = LocalDateTime.now();
        var item = itemService.create(new ItemRequest("Item", first.getId(), batch.getId(),
                BigDecimal.ONE, BigDecimal.ONE, null, now, null));
        assertThrows(ResourceConflictException.class, () -> itemService.update(item.id(),
                new ItemRequest("Item", second.getId(), batch.getId(), BigDecimal.ONE, BigDecimal.ONE, null, now, null)));
        itemService.delete(item.id());
        var deactivatedItem = items.findById(item.id()).orElseThrow();
        assertFalse(deactivatedItem.getActive());
        assertEquals(0, deactivatedItem.getCurrentQuantity().compareTo(BigDecimal.ONE));
        assertFalse(productService.findById(first.getId()).unitChangeAllowed());
        assertThrows(ResourceConflictException.class, () -> productService.update(first.getId(),
                new ProductRequest("History first", null, BaseUnit.KG, List.of())));
    }

    @Test
    void simultaneousAllocationsCannotExceedTheBatch() throws Exception {
        var product = products.saveAndFlush(Product.builder()
                .name("Concurrent allocation").baseUnit(BaseUnit.KG).active(true).suppliers(Set.of()).build());
        var batch = batches.saveAndFlush(Batch.builder()
                .product(product).intakeDate(LocalDate.now()).originalQuantity(new BigDecimal("10")).build());
        var request = new ItemRequest("Item", product.getId(), batch.getId(),
                new BigDecimal("7"), new BigDecimal("7"), null, LocalDateTime.now(), null);
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<Boolean> allocate = () -> {
                if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start timed out");
                try {
                    itemService.create(request);
                    return true;
                } catch (ResourceConflictException ex) {
                    return false;
                }
            };
            var first = executor.submit(allocate);
            var second = executor.submit(allocate);
            start.countDown();
            int successes = (first.get(30, TimeUnit.SECONDS) ? 1 : 0) + (second.get(30, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successes);
            assertEquals(1, items.findByBatchId(batch.getId()).size());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void deletingBatchDeactivatesItemsWithoutDeletingHistory() {
        var product = products.saveAndFlush(Product.builder()
                .name("Deletion allocation").baseUnit(BaseUnit.KG).active(true).suppliers(Set.of()).build());
        var batch = batches.saveAndFlush(Batch.builder()
                .product(product).intakeDate(LocalDate.now()).originalQuantity(new BigDecimal("10")).build());
        var request = new ItemRequest("Item", product.getId(), batch.getId(),
                new BigDecimal("7"), new BigDecimal("7"), null, LocalDateTime.now(), null);
        var created = itemService.create(request);
        assertThrows(ResourceConflictException.class, () -> batchService.delete(batch.getId()));
        removeStock(created.id(), "Item", new BigDecimal("7"));
        batchService.delete(batch.getId());
        assertEquals(false, batches.findById(batch.getId()).orElseThrow().getActive());
        assertEquals(false, items.findById(created.id()).orElseThrow().getActive());
        assertEquals(2, eventItems.findByItemId(created.id()).size());
    }
}
