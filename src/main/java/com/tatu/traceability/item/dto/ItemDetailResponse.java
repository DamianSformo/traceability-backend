package com.tatu.traceability.item.dto;

import com.tatu.traceability.batch.Batch;
import com.tatu.traceability.eventitem.EventItem;
import com.tatu.traceability.item.Item;
import com.tatu.traceability.product.BaseUnit;
import com.tatu.traceability.product.Product;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public record ItemDetailResponse(
        Long id,
        String name,
        String productName,
        Integer batchId,
        String supplierName,
        BigDecimal currentQuantity,
        String locationName,
        Boolean active,
        LocalDateTime createdDate,
        LocalDate expirationDate,
        BaseUnit baseUnit,
        List<EventDetail> events
) {
    public static ItemDetailResponse fromEntity(Item item, List<EventItem> eventItems) {
        Product product = item.getProduct() != null ? item.getProduct() : (item.getBatch() != null ? item.getBatch().getProduct() : null);
        Batch batch = item.getBatch();

        List<EventDetail> eventDetails = eventItems == null ? List.of() : eventItems.stream()
                .sorted(Comparator.comparing(EventItem::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(EventDetail::fromEntity)
                .toList();

        return new ItemDetailResponse(
                item.getId(),
                item.getName(),
                product != null ? product.getName() : null,
                batch != null ? batch.getId() : null,
                batch != null && batch.getSupplier() != null ? batch.getSupplier().getName() : null,
                item.getCurrentQuantity(),
                item.getLocation() != null ? item.getLocation().getName() : null,
                item.getActive(),
                item.getCreatedDate(),
                item.getExpirationDate(),
                product != null ? product.getBaseUnit() : null,
                eventDetails
        );
    }

    public record EventDetail(
            Long id,
            Long eventId,
            String name,
            String role,
            LocalDateTime eventDate,
            String description,
            BigDecimal quantity,
            String unit,
            BigDecimal quantityBefore,
            BigDecimal quantityAfter,
            Integer locationBeforeId,
            String locationBeforeName,
            Integer locationAfterId,
            String locationAfterName
    ) {
        public static EventDetail fromEntity(EventItem eventItem) {
            var event = eventItem.getEvent();
            var item = eventItem.getItem();
            var product = item != null
                    ? (item.getProduct() != null
                            ? item.getProduct()
                            : (item.getBatch() != null ? item.getBatch().getProduct() : null))
                    : null;
            String eventRole = event != null && event.getRole() != null ? event.getRole().name() : null;
            String unit = product != null && product.getBaseUnit() != null
                    ? product.getBaseUnit().displayName()
                    : null;
            return new EventDetail(
                    eventItem.getId(),
                    event != null ? event.getId() : null,
                    eventItem.getName(),
                    eventRole,
                    event != null ? event.getEventDate() : null,
                    event != null ? event.getDescription() : null,
                    eventItem.getQuantity(),
                    unit,
                    eventItem.getQuantityBefore(),
                    eventItem.getQuantityAfter(),
                    eventItem.getLocationBeforeId(),
                    eventItem.getLocationBeforeName(),
                    eventItem.getLocationAfterId(),
                    eventItem.getLocationAfterName()
            );
        }
    }
}
