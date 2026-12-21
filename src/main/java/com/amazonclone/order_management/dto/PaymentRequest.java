package com.amazonclone.order_management.dto;

import com.amazonclone.order_management.entity.PaymentMethod;

import jakarta.validation.constraints.NotNull;

public record PaymentRequest(

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        @NotNull(message = "Simulation result is required")
        Boolean simulateSuccess

) {
}