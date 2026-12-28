package com.tatu.traceability.item.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ItemResponse(
        Long id,
        String name,
        Integer productId,
        Integer batchId,
        String quantity,
        BigDecimal currentQuantity,
        Integer locationId,
        String locationName,
        Boolean stock,
        LocalDateTime createdDate,
        LocalDate expirationDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        QRResponse qr
) {
    public static ItemResponse fromEntity(com.tatu.traceability.item.Item i) {
        String unit = i.getProduct() != null && i.getProduct().getBaseUnit() != null
                ? i.getProduct().getBaseUnit().toString()
                : "";
        String quantityStr = i.getInitialQuantity() != null
                ? i.getInitialQuantity() + " " + unit
                : null;

        return new ItemResponse(
                i.getId(),
                i.getName(),
                i.getProduct() != null ? i.getProduct().getId() : null,
                i.getBatch() != null ? (i.getBatch().getId() != null ? i.getBatch().getId().intValue() : null) : null,
                quantityStr,
                i.getCurrentQuantity(),
                i.getLocation() != null ? i.getLocation().getId() : null,
                i.getLocation() != null ? i.getLocation().getName() : null,
                i.getCurrentQuantity() != null && i.getCurrentQuantity().compareTo(BigDecimal.ZERO) > 0,
                i.getCreatedDate(),
                i.getExpirationDate(),
                i.getCreatedAt(),
                i.getUpdatedAt(),
                i.getQr() != null ? QRResponse.fromEntity(i.getQr()) : null
        );
    }
}
