package com.tatu.traceability.batch.dto;

import com.tatu.traceability.batch.Batch;
import com.tatu.traceability.batch.BatchAllocation;
import com.tatu.traceability.item.Item;
import java.time.LocalDateTime;
import java.util.List;

public record BatchResponse(
        Integer id,
        Integer productId,
        java.time.LocalDate intakeDate,
        String quantity,
        java.math.BigDecimal remainingQuantity,
        Integer supplierId,
        String supplier,
        java.math.BigDecimal price,
        java.time.LocalDate originalExpirationDate,
        Boolean stock,
        java.time.LocalDateTime createdAt,
        java.time.LocalDateTime updatedAt
) {
    public static BatchResponse fromEntity(Batch b, List<Item> items) {
        var productUnit = b.getProduct() != null ? b.getProduct().getBaseUnit() : null;
        String quantityStr = b.getOriginalQuantity() != null
                ? b.getOriginalQuantity() + " " + (productUnit != null ? productUnit.toString() : "")
                : null;

        Boolean stock = null;
        if (items.stream().anyMatch(item -> Boolean.TRUE.equals(item.getActive()))) {
            stock = items.stream()
                    .anyMatch(item -> Boolean.TRUE.equals(item.getActive()) && item.getCurrentQuantity() != null && item.getCurrentQuantity().signum() > 0);
        }

        return new BatchResponse(
                b.getId(),
                b.getProduct() != null ? b.getProduct().getId() : null,
                b.getIntakeDate(),
                quantityStr,
                BatchAllocation.remaining(b, items),
                b.getSupplier() != null ? b.getSupplier().getId() : null,
                b.getSupplier() != null ? b.getSupplier().getName() : null,
                b.getPrice(),
                b.getOriginalExpirationDate(),
                stock,
                b.getCreatedAt(),
                b.getUpdatedAt()
        );
    }
}
