package com.tatu.traceability.product;

import java.math.BigDecimal;

/**
 * Enum mapping for product.base_unit column.
 * Values: G, KG, ML, L, UNIT
 */
public enum BaseUnit {
    G("g"),
    KG("kg"),
    ML("ml"),
    L("lt"),
    UNIT("u");

    private final String displayName;

    BaseUnit(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public void validateQuantity(BigDecimal quantity) {
        if (quantity == null) {
            throw new IllegalArgumentException("Quantity is required");
        }
        if (!acceptsQuantity(quantity)) {
            throw new IllegalArgumentException(requiresWholeQuantity()
                    ? "Quantity must be a whole number for unit " + this
                    : "Quantity must have at most 3 decimal places for unit " + this);
        }
    }

    public boolean acceptsQuantity(BigDecimal quantity) {
        return quantity != null && quantity.stripTrailingZeros().scale() <= (requiresWholeQuantity() ? 0 : 3);
    }

    public boolean requiresWholeQuantity() {
        return this == G || this == ML || this == UNIT;
    }
}
