package com.tatu.traceability.supplier.dto;

import com.tatu.traceability.supplier.Supplier;

public record SupplierLiteResponse(
        Integer id,
        String name
) {
    public static SupplierLiteResponse fromEntity(Supplier supplier) {
        return new SupplierLiteResponse(
                supplier.getId(),
                supplier.getName()
        );
    }
}
