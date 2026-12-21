package com.amazonclone.order_management.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_order",
                        columnNames = "order_id"
                )
        }
)
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "order_id",
            nullable = false,
            unique = true
    )
    @Getter
    private Order order;

    @Column(nullable = false, precision = 12, scale = 2)
    @Getter
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Getter
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Getter
    private PaymentStatus status;

    @Column(unique = true)
    @Getter
    private String transactionReference;

    @Column(nullable = false, updatable = false)
    @Getter
    private Instant createdAt;

    @Column(nullable = false)
    @Getter
    private Instant updatedAt;

    protected Payment() {
    }

    public Payment(
            Order order,
            BigDecimal amount,
            PaymentMethod paymentMethod) {

        this.order = order;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.status = PaymentStatus.PENDING;
    }

    public void markSuccessful(String transactionReference) {

        this.status = PaymentStatus.SUCCESS;
        this.transactionReference = transactionReference;
    }

    public void markFailed(String transactionReference) {

        this.status = PaymentStatus.FAILED;
        this.transactionReference = transactionReference;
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
}