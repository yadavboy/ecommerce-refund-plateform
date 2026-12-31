package com.ecommerce.product.entity;

import com.ecommerce.product.enums.ProductStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long productId;

    @Column(nullable = false, length = 150)
    private String productName;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer availableQuantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProductStatus status;

    @Column(
            name = "product_created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "TIMESTAMP(6)"
    )
    private Instant productCreatedAt;

    @Column(
            name = "product_updated_at",
            columnDefinition = "TIMESTAMP(6)"
    )
    private Instant productUpdatedAt;

    /**
     * Sets default status and timestamps before inserting a product.
     */
    @PrePersist
    public void prePersist() {

        Instant now = Instant.now();

        this.productCreatedAt = now;
        this.productUpdatedAt = now;

        if (this.status == null) {
            this.status = availableQuantity != null && availableQuantity > 0
                    ? ProductStatus.ACTIVE
                    : ProductStatus.OUT_OF_STOCK;
        }
    }

    /**
     * Updates the modification timestamp before updating a product.
     */
    @PreUpdate
    public void preUpdate() {
        this.productUpdatedAt = Instant.now();
    }
}