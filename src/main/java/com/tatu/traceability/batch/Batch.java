package com.tatu.traceability.batch;

import com.tatu.traceability.product.Product;
import com.tatu.traceability.supplier.Supplier;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "batch")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Batch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "intake_date", nullable = false)
    private LocalDate intakeDate;

    @Column(name = "original_quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal originalQuantity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Column(name = "price", precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "active", nullable = false, columnDefinition = "TINYINT(1)")
    @Builder.Default
    private Boolean active = Boolean.TRUE;

    @Column(name = "original_expiration_date")
    private LocalDate originalExpirationDate;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
