package com.tatu.traceability.item.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ItemRequest(
        @NotNull @Size(min = 1, max = 150) String name,
        @NotNull Integer productId,
        Integer batchId,
        @NotNull java.math.BigDecimal initialQuantity,
        @NotNull java.math.BigDecimal currentQuantity,
        Integer locationId,
        @NotNull java.time.LocalDateTime createdDate,
        java.time.LocalDate expirationDate
) {
}
