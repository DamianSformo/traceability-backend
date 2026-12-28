package com.tatu.traceability.supplier.dto;

import com.tatu.traceability.supplier.Supplier;

import java.time.LocalDateTime;

public record SupplierResponse(
        Integer id,
        String name,
        String web,
        String phone,
        String address,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static SupplierResponse fromEntity(Supplier supplier) {
        return new SupplierResponse(
                supplier.getId(),
                supplier.getName(),
                supplier.getWeb(),
                supplier.getPhone(),
                supplier.getAddress(),
                supplier.getCreatedAt(),
                supplier.getUpdatedAt()
        );
    }
}
