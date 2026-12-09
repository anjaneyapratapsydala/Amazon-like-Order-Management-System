
package com.amazonclone.order_management.repository;

import com.amazonclone.order_management.entity.Cart;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {

    Optional<Cart> findByUserEmail(String email);

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Cart> findWithItemsByUserEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT c FROM Cart c
    WHERE c.user.email = :email
    """)
    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Cart> findWithItemsByUserEmailForUpdate(
            @Param("email") String email
    );
}
