package com.tatu.traceability.item.dto;

import com.tatu.traceability.batch.Batch;
import com.tatu.traceability.item.Item;
import com.tatu.traceability.product.Product;
import java.time.LocalDate;

public record ItemLiteResponse(
        Long id,
        String itemName,
        String productName,
        String supplierName,
        Integer batchId,
        String quantity,
        String qrCode,
        LocalDate expirationDate,
        String location,
        Integer locationId
) {
    public static ItemLiteResponse fromEntity(Item item) {
        Product product = item.getProduct() != null
                ? item.getProduct()
                : (item.getBatch() != null ? item.getBatch().getProduct() : null);
        Batch batch = item.getBatch();
        String unit = product != null && product.getBaseUnit() != null
                ? product.getBaseUnit().toString()
                : "";
        String quantityStr = item.getCurrentQuantity() != null ? 
                item.getCurrentQuantity() + " " + unit : 
                null;
        
        return new ItemLiteResponse(
                item.getId(),
                item.getName(),
                product != null ? product.getName() : null,
                batch != null && batch.getSupplier() != null ? batch.getSupplier().getName() : null,
                batch != null ? batch.getId() : null,
                quantityStr,
                item.getQr() != null ? item.getQr().getCode() : null,
                item.getExpirationDate(),
                item.getLocation() != null ? item.getLocation().getName() : null,
                item.getLocation() != null ? item.getLocation().getId() : null
        );
    }
}
