package com.amazonclone.order_management.service;

import com.amazonclone.order_management.dto.PaymentRequest;
import com.amazonclone.order_management.dto.PaymentResponse;

import com.amazonclone.order_management.entity.Order;
import com.amazonclone.order_management.entity.OrderItem;
import com.amazonclone.order_management.entity.OrderStatus;

import com.amazonclone.order_management.entity.Payment;
import com.amazonclone.order_management.entity.PaymentStatus;

import com.amazonclone.order_management.exception.DuplicateResourceException;
import com.amazonclone.order_management.exception.InvalidOperationException;
import com.amazonclone.order_management.exception.ResourceNotFoundException;

import com.amazonclone.order_management.repository.OrderRepository;
import com.amazonclone.order_management.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final InventoryService inventoryService;

    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            InventoryService inventoryService) {

        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.inventoryService = inventoryService;
    }

    // Initiate payment
    @Transactional
    public PaymentResponse initiatePayment(
            Long orderId,
            String email,
            PaymentRequest request) {

        // 1. Find order belonging to authenticated user
        Order order = orderRepository
                .findByIdAndUserEmailForUpdate(orderId, email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: " + orderId
                        )
                );

        // 2. Validate order status
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new InvalidOperationException(
                    "Payment is not allowed for order with status: "
                            + order.getStatus()
            );
        }

        // 3. Prevent duplicate payment
        if (paymentRepository.findByOrderId(orderId).isPresent()) {
            throw new DuplicateResourceException(
                    "Payment already exists for order id: " + orderId
            );
        }

        // 4. Create payment record
        Payment payment = new Payment(
                order,
                order.getTotalAmount(),
                request.paymentMethod()
        );

        paymentRepository.save(payment);

        // Generate simulated transaction reference
        String transactionReference =
                "TXN-" + UUID.randomUUID();

        // 5. Simulate successful payment
        if (Boolean.TRUE.equals(request.simulateSuccess())) {

            // Commit all reserved inventory
            for (OrderItem item : order.getItems()) {

                inventoryService.confirmReservation(
                        item.getProduct().getId(),
                        item.getQuantity()
                );
            }

            order.confirmOrder();

            payment.markSuccessful(transactionReference);

        } else {

            // Release all reserved inventory
            for (OrderItem item : order.getItems()) {

                inventoryService.releaseReservation(
                        item.getProduct().getId(),
                        item.getQuantity()
                );
            }

            order.cancelOrder();

            payment.markFailed(transactionReference);
        }

        // 6. Persist updated entities
        orderRepository.save(order);

        Payment savedPayment =
                paymentRepository.save(payment);

        // 7. Return response
        return mapToResponse(savedPayment);
    }

    // Retrieve payment by ID
    @Transactional(readOnly = true)
    public PaymentResponse getPayment(
            Long paymentId,
            String email) {

        Payment payment = paymentRepository
                .findByIdAndOrderUserEmail(paymentId, email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Payment not found with id: " + paymentId
                        )
                );

        return mapToResponse(payment);
    }

    // Retrieve payment associated with an order
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrder(
            Long orderId,
            String email) {

        Order order = orderRepository
                .findByIdAndUserEmail(orderId, email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: " + orderId
                        )
                );

        Payment payment = paymentRepository
                .findByOrderId(order.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Payment not found for order id: " + orderId
                        )
                );

        return mapToResponse(payment);
    }

    private PaymentResponse mapToResponse(Payment payment) {

        return new PaymentResponse(
                payment.getId(),
                payment.getOrder().getId(),
                payment.getAmount(),
                payment.getPaymentMethod().name(),
                payment.getStatus().name(),
                payment.getTransactionReference(),
                payment.getCreatedAt()
        );
    }
}