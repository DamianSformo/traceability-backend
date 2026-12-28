package com.tatu.traceability.location.dto;

import com.tatu.traceability.location.LocationType;

import java.time.LocalDateTime;

public record LocationResponse(
        Integer id,
        String name,
        String typeDisplayName,
        Boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        long productCount
) {
    public static LocationResponse fromEntity(com.tatu.traceability.location.Location location, long productCount) {
        String typeDisplayName = location.getType() == null
                ? null
                : LocationType.valueOf(location.getType()).displayName();
        return new LocationResponse(
                location.getId(),
                location.getName(),
                typeDisplayName,
                location.getActive(),
                location.getCreatedAt(),
                location.getUpdatedAt(),
                productCount
        );
    }
}
