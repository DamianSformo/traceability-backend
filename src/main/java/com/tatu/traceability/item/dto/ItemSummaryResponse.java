package com.tatu.traceability.item.dto;

public record ItemSummaryResponse(
        long activeProducts,
        long expiringSoonProducts,
        long expiredProducts
) {
}
