package com.tatu.traceability.category.dto;

import com.tatu.traceability.category.Category;

public record CategoryLiteResponse(
        Integer id,
        String name
) {
    public static CategoryLiteResponse fromEntity(Category category) {
        return new CategoryLiteResponse(
                category.getId(),
                category.getName()
        );
    }
}
