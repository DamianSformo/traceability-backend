package com.tatu.traceability.eventitem.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransformationOutputRequest(
        @NotNull @Size(min = 1, max = 150) String name,
        @NotNull @Positive BigDecimal quantity,
        LocalDate expirationDate,
        Integer locationId
) {
}
