package com.tatu.traceability.product;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = false)
public class BaseUnitConverter implements AttributeConverter<BaseUnit, String> {

    @Override
    public String convertToDatabaseColumn(BaseUnit attribute) {
        if (attribute == null) return null;
        return switch (attribute) {
            case G -> "g";
            case KG -> "kg";
            case ML -> "ml";
            case L -> "lt";
            case UNIT -> "u";
        };
    }

    @Override
    public BaseUnit convertToEntityAttribute(String dbData) {
        if (dbData == null) return null;
        return switch (dbData) {
            case "g", "G" -> BaseUnit.G;
            case "kg", "KG" -> BaseUnit.KG;
            case "ml", "ML" -> BaseUnit.ML;
            case "lt", "l", "L" -> BaseUnit.L;
            case "u", "unit", "UNIT" -> BaseUnit.UNIT;
            default -> throw new IllegalArgumentException("Unknown BaseUnit value: " + dbData);
        };
    }
}
