package com.tatu.traceability.item.dto;

import com.tatu.traceability.batch.Batch;
import com.tatu.traceability.item.Item;
import com.tatu.traceability.supplier.Supplier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ItemDetailResponseTest {

    @Test
    void includesSupplierFromOriginBatch() {
        var supplier = Supplier.builder().name("Mercado Local").build();
        var item = Item.builder().batch(Batch.builder().supplier(supplier).build()).build();

        assertEquals("Mercado Local", ItemDetailResponse.fromEntity(item, List.of()).supplierName());
    }

    @Test
    void handlesMissingBatchOrSupplier() {
        var withoutBatch = Item.builder().build();
        var withoutSupplier = Item.builder().batch(Batch.builder().build()).build();

        assertNull(ItemDetailResponse.fromEntity(withoutBatch, List.of()).supplierName());
        assertNull(ItemDetailResponse.fromEntity(withoutSupplier, List.of()).supplierName());
    }
}
