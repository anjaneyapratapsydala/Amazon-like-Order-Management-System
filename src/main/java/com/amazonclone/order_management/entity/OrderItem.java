
package com.amazonclone.order_management.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    @Getter
    @Setter
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @Getter
    private Product product;

    @Column(nullable = false)
    @Getter
    private String productName;

    @Column(nullable = false, precision = 12, scale = 2)
    @Getter
    private BigDecimal unitPrice;

    @Column(nullable = false)
    @Getter
    private int quantity;

    @Column(nullable = false, precision = 12, scale = 2)
    @Getter
    private BigDecimal lineTotal;

    protected OrderItem() {
    }

    public OrderItem(
            Product product,
            String productName,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal) {

        this.product = product;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.lineTotal = lineTotal;
    }
}
