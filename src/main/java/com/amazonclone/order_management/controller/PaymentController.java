package com.amazonclone.order_management.controller;

import com.amazonclone.order_management.dto.PaymentRequest;
import com.amazonclone.order_management.dto.PaymentResponse;

import com.amazonclone.order_management.service.PaymentService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // 1. Initiate payment
    @PostMapping("/orders/{orderId}")
    public ResponseEntity<PaymentResponse> initiatePayment(
            Authentication authentication,
            @PathVariable Long orderId,
            @Valid @RequestBody PaymentRequest request) {

        String email = authentication.getName();

        PaymentResponse response =
                paymentService.initiatePayment(
                        orderId,
                        email,
                        request
                );

        return ResponseEntity.ok(response);
    }

    // 2. Get payment details
    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentResponse> getPayment(
            Authentication authentication,
            @PathVariable Long paymentId) {

        String email = authentication.getName();

        return ResponseEntity.ok(
                paymentService.getPayment(paymentId, email)
        );
    }
}