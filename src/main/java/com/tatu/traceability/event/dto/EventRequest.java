package com.tatu.traceability.event.dto;

import com.tatu.traceability.eventitem.EventItemRole;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record EventRequest(
        @NotNull EventItemRole role,
        @NotNull LocalDateTime eventDate,
        String description
) {
}
