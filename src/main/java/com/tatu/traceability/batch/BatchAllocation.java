package com.tatu.traceability.batch;

import com.tatu.traceability.item.Item;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public final class BatchAllocation {
    private BatchAllocation() {}

    public static BigDecimal allocated(List<Item> items) {
        return items.stream()
                .filter(item -> Boolean.TRUE.equals(item.getActive()))
                .map(Item::getBatchAllocationQuantity)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public static BigDecimal remaining(Batch batch, List<Item> items) {
        return batch.getOriginalQuantity().subtract(allocated(items)).max(BigDecimal.ZERO);
    }
}
