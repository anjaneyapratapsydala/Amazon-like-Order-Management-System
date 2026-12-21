package com.amazonclone.order_management.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(

        Long paymentId,

        Long orderId,

        BigDecimal amount,

        String paymentMethod,

        String status,

        String transactionReference,

        Instant createdAt

) {
}