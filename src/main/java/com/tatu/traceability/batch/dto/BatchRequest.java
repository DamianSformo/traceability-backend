package com.tatu.traceability.batch.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BatchRequest(
        @NotNull Integer productId,
        @NotNull java.time.LocalDate intakeDate,
        @NotNull java.math.BigDecimal originalQuantity,
        Integer supplierId,
        java.math.BigDecimal price,
        java.time.LocalDate originalExpirationDate
) {
}
