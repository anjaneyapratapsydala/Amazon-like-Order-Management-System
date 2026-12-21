
package com.amazonclone.order_management.controller;

import com.amazonclone.order_management.dto.CheckoutRequest;
import com.amazonclone.order_management.dto.OrderResponse;
import com.amazonclone.order_management.dto.PaymentResponse;
import com.amazonclone.order_management.service.OrderService;

import com.amazonclone.order_management.service.PaymentService;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final PaymentService paymentService;

    public OrderController(
            OrderService orderService,
            PaymentService paymentService) {

        this.orderService = orderService;
        this.paymentService = paymentService;
    }

    // 1. Checkout and place order
    @PostMapping("/checkout")
    public ResponseEntity<OrderResponse> checkout(
            Authentication authentication,
            @Valid @RequestBody CheckoutRequest request) {

        String email = authentication.getName();

        OrderResponse response =
                orderService.checkout(email, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Get logged-in user's orders
    @GetMapping
    public ResponseEntity<List<OrderResponse>> getMyOrders(
            Authentication authentication) {

        String email = authentication.getName();

        return ResponseEntity.ok(
                orderService.getMyOrders(email)
        );
    }

    // 3. Get a specific order
    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrderById(
            Authentication authentication,
            @PathVariable Long orderId) {

        String email = authentication.getName();

        return ResponseEntity.ok(
                orderService.getOrderById(orderId, email)
        );
    }

    @GetMapping("/{orderId}/payment")
    public ResponseEntity<PaymentResponse> getPaymentByOrder(
            Authentication authentication,
            @PathVariable Long orderId) {

        String email = authentication.getName();

        return ResponseEntity.ok(
                paymentService.getPaymentByOrder(orderId, email)
        );
    }
}

