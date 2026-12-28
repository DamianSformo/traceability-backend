package com.tatu.traceability.item.dto;

import java.time.LocalDateTime;

public record QRResponse(
        Long id,
        String code,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static QRResponse fromEntity(com.tatu.traceability.qr.QR qr) {
        return new QRResponse(
                qr.getId(),
                qr.getCode(),
                qr.getStatus(),
                qr.getCreatedAt(),
                qr.getUpdatedAt()
        );
    }
}
