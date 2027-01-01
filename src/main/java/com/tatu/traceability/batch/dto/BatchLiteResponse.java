package com.tatu.traceability.batch.dto;

import com.tatu.traceability.batch.Batch;
import com.tatu.traceability.batch.BatchAllocation;
import com.tatu.traceability.item.Item;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record BatchLiteResponse(
        Integer id,
        String productName,
        String supplierName,
        String quantity,
        BigDecimal price,
        LocalDate intakeDate,
        long itemsGenerated,
        long activeItemsCount,
        Boolean stock,
        Boolean fullyAllocated
) {
    public static BatchLiteResponse fromEntity(Batch batch, long itemsGenerated, List<Item> items) {
        long activeItemsCount = items.stream()
                .filter(item -> Boolean.TRUE.equals(item.getActive()))
                .count();
        Boolean stock = null;
        if (items.stream().anyMatch(item -> Boolean.TRUE.equals(item.getActive()))) {
            stock = items.stream()
                    .anyMatch(item -> Boolean.TRUE.equals(item.getActive()) && item.getCurrentQuantity() != null && item.getCurrentQuantity().signum() > 0);
        }

        var productUnit = batch.getProduct() != null ? batch.getProduct().getBaseUnit() : null;
        String quantityStr = batch.getOriginalQuantity() != null ?
                batch.getOriginalQuantity() + " " + (productUnit != null ? productUnit.displayName() : "") :
                null;

        Boolean fullyAllocated = BatchAllocation.remaining(batch, items).signum() == 0;
        
        return new BatchLiteResponse(
                batch.getId(),
                batch.getProduct() != null ? batch.getProduct().getName() : null,
                batch.getSupplier() != null ? batch.getSupplier().getName() : null,
                quantityStr,
                batch.getPrice(),
                batch.getIntakeDate(),
                itemsGenerated,
                activeItemsCount,
                stock,
                fullyAllocated
        );
    }
}
