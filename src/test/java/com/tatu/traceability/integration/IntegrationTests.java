package com.tatu.traceability.integration;

import com.tatu.traceability.batch.dto.BatchRequest;
import com.tatu.traceability.batch.dto.BatchResponse;
import com.tatu.traceability.batch.BatchService;
import com.tatu.traceability.event.dto.EventRequest;
import com.tatu.traceability.event.dto.EventResponse;
import com.tatu.traceability.event.EventService;
import com.tatu.traceability.eventitem.dto.EventItemRequest;
import com.tatu.traceability.eventitem.dto.EventItemResponse;
import com.tatu.traceability.eventitem.EventItemService;
import com.tatu.traceability.item.dto.ItemRequest;
import com.tatu.traceability.item.dto.ItemResponse;
import com.tatu.traceability.item.ItemService;
import com.tatu.traceability.product.dto.ProductRequest;
import com.tatu.traceability.product.dto.ProductResponse;
import com.tatu.traceability.product.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@SpringBootTest
public class IntegrationTests extends com.tatu.traceability.AuthTestProperties {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("traceability")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
    }

    @Autowired
    ProductService productService;
    @Autowired
    BatchService batchService;
    @Autowired
    ItemService itemService;
    @Autowired
    EventService eventService;
    @Autowired
    EventItemService eventItemService;

    @Test
    public void fullFlowCreatesProductBatchItemEventEventItem() {
        // Product
        ProductRequest pReq = new ProductRequest("Tomato", null, com.tatu.traceability.product.BaseUnit.KG, java.util.List.of());
        ProductResponse pResp = productService.create(pReq);
        assertNotNull(pResp.id());
        assertEquals("Tomato", pResp.name());

        // Batch
        BatchRequest bReq = new BatchRequest(
                pResp.id(),
                LocalDate.now(),
                new BigDecimal("100.000"),
                null,
                new BigDecimal("10.50"),
                null
        );
        BatchResponse bResp = batchService.create(bReq);
        assertNotNull(bResp.id());
        assertEquals(pResp.id(), bResp.productId());

        // Event (origin for item)
        EventRequest eReq = new EventRequest(com.tatu.traceability.eventitem.EventItemRole.CREACION, LocalDateTime.now(), "desc");
        EventResponse eResp = eventService.create(eReq);
        assertNotNull(eResp.id());

        // Item
        ItemRequest iReq = new ItemRequest(
                "Tomato batch 1",
                pResp.id(),
                bResp.id(),
                new BigDecimal("100.000"),
                new BigDecimal("100.000"),
                null,
                LocalDateTime.now(),
                null
        );
        ItemResponse iResp = itemService.create(iReq);
        assertNotNull(iResp.id());
        assertEquals(bResp.id().longValue(), iResp.batchId().longValue());

        // EventItem
        EventItemRequest eiReq = new EventItemRequest(eResp.id(), iResp.id(), "Tomato batch 1 updated", new BigDecimal("100.000"), null, false, null, null);
        EventItemResponse eiResp = eventItemService.create(eiReq);
        assertNotNull(eiResp.id());
        assertEquals(eResp.id(), eiResp.eventId());
        assertEquals(iResp.id(), eiResp.itemId());
        assertEquals("Tomato batch 1 updated", eiResp.name());
    }
}
