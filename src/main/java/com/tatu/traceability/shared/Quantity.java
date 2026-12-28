package com.tatu.traceability.shared;

import com.tatu.traceability.product.BaseUnit;
import com.tatu.traceability.product.BaseUnitConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Quantity {

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal value;

    @Convert(converter = BaseUnitConverter.class)
    @Column(name = "quantity_unit", nullable = false, length = 10)
    private BaseUnit unit;

    @Override
    public String toString() {
        return value + " " + unit;
    }
}
