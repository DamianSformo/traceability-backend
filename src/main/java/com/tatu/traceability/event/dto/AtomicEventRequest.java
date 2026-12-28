package com.tatu.traceability.event.dto;

import com.tatu.traceability.eventitem.EventItemRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record AtomicEventRequest(
        @NotNull UUID operationKey,
        @NotNull EventItemRole role,
        @NotNull LocalDateTime eventDate,
        String description,
        @NotEmpty List<@NotNull @Valid AtomicEventItemRequest> items
) {}
