package com.tatu.traceability.eventitem.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventItemResponse(
        Long id,
        Long eventId,
        Long itemId,
        String name,
        BigDecimal quantity,
        BigDecimal quantityBefore,
        BigDecimal quantityAfter,
        Integer locationBeforeId,
        String locationBeforeName,
        Integer locationAfterId,
        String locationAfterName,
        LocalDateTime createdAt
) {
    public static EventItemResponse fromEntity(com.tatu.traceability.eventitem.EventItem ei) {
        return new EventItemResponse(
                ei.getId(),
                ei.getEvent() != null ? ei.getEvent().getId() : null,
                ei.getItem() != null ? ei.getItem().getId() : null,
                ei.getName(),
                ei.getQuantity(),
                ei.getQuantityBefore(),
                ei.getQuantityAfter(),
                ei.getLocationBeforeId(),
                ei.getLocationBeforeName(),
                ei.getLocationAfterId(),
                ei.getLocationAfterName(),
                ei.getCreatedAt()
        );
    }
}
