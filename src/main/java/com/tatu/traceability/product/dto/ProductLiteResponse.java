package com.tatu.traceability.product.dto;

import com.tatu.traceability.product.BaseUnit;
import com.tatu.traceability.product.Product;
import com.tatu.traceability.supplier.Supplier;

import java.util.List;

public record ProductLiteResponse(
        Integer id,
        String name,
        String category,
        BaseUnit baseUnit,
        List<Integer> supplierIds
) {
    public static ProductLiteResponse fromEntity(Product product) {
        List<Integer> supplierIds = product.getSuppliers() == null ? List.of() : product.getSuppliers().stream()
                .map(Supplier::getId)
                .sorted()
                .toList();

        return new ProductLiteResponse(
                product.getId(),
                product.getName(),
                product.getCategory() == null ? null : product.getCategory().getName(),
                product.getBaseUnit(),
                supplierIds
        );
    }
}
