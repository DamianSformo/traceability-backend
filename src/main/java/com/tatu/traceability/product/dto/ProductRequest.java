package com.tatu.traceability.product.dto;

import com.tatu.traceability.product.BaseUnit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * DTO for creating/updating products.
 */
public record ProductRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 100) String category,
        @NotNull BaseUnit baseUnit,
        List<Integer> supplierIds
) {
}
