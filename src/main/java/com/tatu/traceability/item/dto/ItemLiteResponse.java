package com.tatu.traceability.item.dto;

import com.tatu.traceability.item.Item;
import java.time.LocalDate;

public record ItemLiteResponse(
        Long id,
        String itemName,
        String quantity,
        String qrCode,
        LocalDate expirationDate,
        String location,
        Integer locationId
) {
    public static ItemLiteResponse fromEntity(Item item) {
        String unit = item.getProduct() != null && item.getProduct().getBaseUnit() != null
                ? item.getProduct().getBaseUnit().toString()
                : "";
        String quantityStr = item.getCurrentQuantity() != null ? 
                item.getCurrentQuantity() + " " + unit : 
                null;
        
        return new ItemLiteResponse(
                item.getId(),
                item.getName(),
                quantityStr,
                item.getQr() != null ? item.getQr().getCode() : null,
                item.getExpirationDate(),
                item.getLocation() != null ? item.getLocation().getName() : null,
                item.getLocation() != null ? item.getLocation().getId() : null
        );
    }
}
