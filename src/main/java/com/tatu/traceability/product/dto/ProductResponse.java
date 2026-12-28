package com.tatu.traceability.product.dto;

import com.tatu.traceability.product.Product;
import com.tatu.traceability.product.BaseUnit;
import com.tatu.traceability.supplier.Supplier;

import java.time.LocalDateTime;
import java.util.List;

public record ProductResponse(
        Integer id,
        String name,
        String category,
        BaseUnit baseUnit,
        boolean unitChangeAllowed,
        Boolean active,
        List<Integer> supplierIds,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ProductResponse fromEntity(Product p, boolean unitChangeAllowed) {
        List<Integer> supplierIds = p.getSuppliers() == null ? List.of() : p.getSuppliers().stream()
                .map(Supplier::getId)
                .sorted()
                .toList();

        return new ProductResponse(
                p.getId(),
                p.getName(),
                p.getCategory() == null ? null : p.getCategory().getName(),
                p.getBaseUnit(),
                unitChangeAllowed,
                p.getActive(),
                supplierIds,
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }
}
