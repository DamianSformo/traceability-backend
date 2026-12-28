package com.tatu.traceability.integration;

import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.event.AtomicEventService;
import com.tatu.traceability.event.EventRepository;
import com.tatu.traceability.event.dto.AtomicEventItemRequest;
import com.tatu.traceability.event.dto.AtomicEventRequest;
import com.tatu.traceability.eventitem.EventItemRepository;
import com.tatu.traceability.eventitem.EventItemRole;
import com.tatu.traceability.eventitem.dto.TransformationOutputRequest;
import com.tatu.traceability.item.Item;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.product.BaseUnit;
import com.tatu.traceability.product.Product;
import com.tatu.traceability.product.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "app.seed-data=false")
class AtomicEventIntegrationTest extends com.tatu.traceability.AuthTestProperties {
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired AtomicEventService service;
    @Autowired ProductRepository products;
    @Autowired ItemRepository items;
    @Autowired EventRepository events;
    @Autowired EventItemRepository eventItems;

    private Item createItem(String name) {
        var product = products.saveAndFlush(Product.builder()
                .name("Product " + UUID.randomUUID()).baseUnit(BaseUnit.KG)
                .active(true).inventoryHistory(true).suppliers(Set.of()).build());
        return items.saveAndFlush(Item.builder().name(name).product(product)
                .initialQuantity(BigDecimal.TEN).currentQuantity(BigDecimal.TEN)
                .createdDate(LocalDateTime.now()).build());
    }

    private AtomicEventItemRequest entry(Item item, String quantity) {
        return new AtomicEventItemRequest(item.getId(), item.getName(), new BigDecimal(quantity),
                null, false, null, null);
    }

    @Test
    void rollsBackAllItemsAndOutputWhenLaterItemFails() {
        var first = createItem("First");
        var second = createItem("Second");
        var beforeItems = items.count();
        var beforeEvents = events.count();
        var beforeLinks = eventItems.count();
        var primary = new AtomicEventItemRequest(first.getId(), first.getName(), BigDecimal.ONE,
                null, false, null, new TransformationOutputRequest("Output", BigDecimal.ONE, null, null));
        var request = new AtomicEventRequest(UUID.randomUUID(), EventItemRole.CREACION_ITEM,
                LocalDateTime.now(), null, List.of(primary, entry(second, "100")));
        assertThrows(IllegalArgumentException.class, () -> service.create(request));
        assertEquals(beforeEvents, events.count());
        assertEquals(beforeLinks, eventItems.count());
        assertEquals(beforeItems, items.count());
        assertEquals(0, items.findById(first.getId()).orElseThrow().getCurrentQuantity().compareTo(BigDecimal.TEN));
        assertEquals(0, items.findById(second.getId()).orElseThrow().getCurrentQuantity().compareTo(BigDecimal.TEN));
    }

    @Test
    void concurrentRetriesApplyOnceAndRejectDifferentPayload() throws Exception {
        var first = createItem("One");
        var second = createItem("Two");
        var request = new AtomicEventRequest(UUID.randomUUID(), EventItemRole.CONSUMO,
                LocalDateTime.now(), null, List.of(entry(first, "2"), entry(second, "3")));
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<com.tatu.traceability.event.dto.EventResponse> create = () -> {
                if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start timed out");
                return service.create(request);
            };
            var one = executor.submit(create);
            var two = executor.submit(create);
            start.countDown();
            var result = one.get(30, TimeUnit.SECONDS);
            assertEquals(result, two.get(30, TimeUnit.SECONDS));
            assertEquals(result, service.create(request));
            assertEquals(2, eventItems.findByEventId(result.id()).size());
            assertEquals(0, items.findById(first.getId()).orElseThrow().getCurrentQuantity().compareTo(new BigDecimal("8")));
            assertEquals(0, items.findById(second.getId()).orElseThrow().getCurrentQuantity().compareTo(new BigDecimal("7")));
            var changed = new AtomicEventRequest(request.operationKey(), request.role(), request.eventDate(),
                    "Different", request.items());
            assertThrows(ResourceConflictException.class, () -> service.create(changed));
        } finally {
            executor.shutdownNow();
        }
    }
}
