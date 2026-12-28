package com.tatu.traceability.eventitem;

import com.tatu.traceability.item.Item;
import com.tatu.traceability.event.Event;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "event_item")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "quantity_before")
    private BigDecimal quantityBefore;

    @Column(name = "quantity_after")
    private BigDecimal quantityAfter;

    @Column(name = "location_before_id", updatable = false)
    private Integer locationBeforeId;

    @Column(name = "location_before_name", length = 100, updatable = false)
    private String locationBeforeName;

    @Column(name = "location_after_id", updatable = false)
    private Integer locationAfterId;

    @Column(name = "location_after_name", length = 100, updatable = false)
    private String locationAfterName;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
