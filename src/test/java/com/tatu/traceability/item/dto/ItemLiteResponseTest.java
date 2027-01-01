package com.tatu.traceability.item.dto;

import com.tatu.traceability.batch.Batch;
import com.tatu.traceability.item.Item;
import com.tatu.traceability.product.Product;
import com.tatu.traceability.supplier.Supplier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemLiteResponseTest {

    @Test
    void includesOriginalProductAndSupplierFromOriginBatch() {
        var product = Product.builder().name("Producto original").build();
        var supplier = Supplier.builder().name("Proveedor de origen").build();
        var batch = Batch.builder().id(8).supplier(supplier).build();
        var item = Item.builder()
                .id(1L)
                .name("Nombre editable del envase")
                .product(product)
                .batch(batch)
                .build();

        var response = ItemLiteResponse.fromEntity(item);

        assertEquals("Nombre editable del envase", response.itemName());
        assertEquals("Producto original", response.productName());
        assertEquals("Proveedor de origen", response.supplierName());
        assertEquals(8, response.batchId());
    }
}
