package com.tatu.traceability.product;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BaseUnitTest {
    @Test
    void allowsFractionsOnlyForKilogramsAndLitres() {
        for (var unit : new BaseUnit[] { BaseUnit.G, BaseUnit.ML, BaseUnit.UNIT }) {
            assertDoesNotThrow(() -> unit.validateQuantity(new BigDecimal("500.000")));
            assertThrows(IllegalArgumentException.class, () -> unit.validateQuantity(new BigDecimal("500.5")));
        }
        for (var unit : new BaseUnit[] { BaseUnit.KG, BaseUnit.L }) {
            assertDoesNotThrow(() -> unit.validateQuantity(new BigDecimal("1.5")));
        }
    }

    @Test
    void limitsKilogramsAndLitresToThreeSignificantDecimalPlaces() {
        for (var unit : new BaseUnit[] { BaseUnit.KG, BaseUnit.L }) {
            assertDoesNotThrow(() -> unit.validateQuantity(new BigDecimal("1234.567")));
            assertDoesNotThrow(() -> unit.validateQuantity(new BigDecimal("0.0010")));
            assertThrows(IllegalArgumentException.class, () -> unit.validateQuantity(new BigDecimal("1.2345")));
            assertThrows(IllegalArgumentException.class, () -> unit.validateQuantity(new BigDecimal("0.0001")));
        }
    }
}
