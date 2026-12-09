package com.amazonclone.order_management.repository;

import com.amazonclone.order_management.entity.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order,Long> {

    @EntityGraph(attributePaths = {"items","items.product"})
    List<Order> findByUserEmailOrderByCreatedAtDesc(String email);


    @EntityGraph(attributePaths = {"items","items.product"})
    Optional<Order> findByIdAndUserEmail(Long orderId, String email);

}