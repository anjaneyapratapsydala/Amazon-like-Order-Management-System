
package com.amazonclone.order_management.entity;

import com.amazonclone.order_management.exception.InvalidOperationException;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id",referencedColumnName = "id", nullable = false)
    @Getter
    private User user;

    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @Getter
    private List<OrderItem> items = new ArrayList<>();

    @Column(nullable = false, precision = 12, scale = 2)
    @Getter
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Getter
    private OrderStatus status;

    @Column(nullable = false, length = 500)
    @Getter
    private String shippingAddress;

    @Column(nullable = false, updatable = false)
    @Getter
    private Instant createdAt;

    @Column(nullable = false)
    @Getter
    private Instant updatedAt;

    protected Order() {
    }

    public Order(User user, String shippingAddress) {
        this.user = user;
        this.shippingAddress = shippingAddress;
        this.status = OrderStatus.PENDING_PAYMENT;
        this.totalAmount = BigDecimal.ZERO;
    }

    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void confirmOrder() {

        if (this.status != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException(
                    "Only pending payment orders can be confirmed"
            );
        }

        this.status = OrderStatus.CONFIRMED;
    }

    public void cancelOrder() {

        if (this.status != OrderStatus.PENDING_PAYMENT && this.status !=OrderStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Only pending payment or confirmed orders can be cancelled"
            );
        }

        this.status = OrderStatus.CANCELLED;
    }

    public void startProcessing() {

        if (this.status != OrderStatus.CONFIRMED) {
            throw new InvalidOperationException(
                    "Only confirmed orders can be processed"
            );
        }

        this.status = OrderStatus.PROCESSING;
    }

    public void shipOrder() {

        if (this.status != OrderStatus.PROCESSING) {
            throw new InvalidOperationException(
                    "Only processing orders can be shipped"
            );
        }

        this.status = OrderStatus.SHIPPED;
    }

    public void deliverOrder() {

        if (this.status != OrderStatus.SHIPPED) {
            throw new InvalidOperationException(
                    "Only shipped orders can be delivered"
            );
        }

        this.status = OrderStatus.DELIVERED;
    }
}
