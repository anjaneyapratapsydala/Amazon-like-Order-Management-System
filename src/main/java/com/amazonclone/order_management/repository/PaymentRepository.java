package com.amazonclone.order_management.repository;

import com.amazonclone.order_management.entity.Payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {

    Optional<Payment> findByOrderId(Long orderId);

    Optional<Payment> findByIdAndOrderUserEmail(
            Long paymentId,
            String email
    );
}