package com.tatu.traceability.eventitem.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EventItemRequest(
        @NotNull Long eventId,
        @NotNull Long itemId,
        @NotNull @Size(min = 1, max = 150) String name,
        @NotNull @PositiveOrZero BigDecimal quantity,
        LocalDate expirationDate,
        Boolean changeLocation,
        Integer locationId,
        @Valid TransformationOutputRequest transformationOutput
) {
}
