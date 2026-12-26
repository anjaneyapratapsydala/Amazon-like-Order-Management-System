package com.amazonclone.order_management.repository;

import com.amazonclone.order_management.entity.Order;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;



public interface OrderRepository extends JpaRepository<Order,Long> {

    @EntityGraph(attributePaths = {"items","items.product"})
    List<Order> findByUserEmailOrderByCreatedAtDesc(String email);


    @EntityGraph(attributePaths = {"items","items.product"})
    Optional<Order> findByIdAndUserEmail(Long orderId, String email);



    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o
        FROM Order o
        LEFT JOIN FETCH o.items items
        LEFT JOIN FETCH items.product
        WHERE o.id = :orderId
        AND o.user.email = :email
        """)
    Optional<Order> findByIdAndUserEmailForUpdate(
            @Param("orderId") Long orderId,
            @Param("email") String email
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o
        FROM Order o
        WHERE o.id = :orderId
        """)
    Optional<Order> findByIdForUpdate(
            @Param("orderId") Long orderId
    );

}