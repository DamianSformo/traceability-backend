package com.tatu.traceability.event.dto;

import com.tatu.traceability.event.Event;
import com.tatu.traceability.eventitem.EventItemRole;

import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        EventItemRole role,
        LocalDateTime eventDate,
        String description,
        LocalDateTime createdAt
) {
    public static EventResponse fromEntity(Event e) {
        return new EventResponse(
                e.getId(),
                e.getRole(),
                e.getEventDate(),
                e.getDescription(),
                e.getCreatedAt()
        );
    }
}
