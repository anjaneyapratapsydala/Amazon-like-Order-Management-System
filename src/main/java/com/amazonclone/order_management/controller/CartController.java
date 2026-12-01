
package com.amazonclone.order_management.controller;

import com.amazonclone.order_management.dto.AddCartItemRequest;
import com.amazonclone.order_management.dto.CartResponse;
import com.amazonclone.order_management.dto.UpdateCartItemRequest;

import com.amazonclone.order_management.service.CartService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    // 1. Add product to cart
    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(
            Authentication authentication,
            @Valid @RequestBody AddCartItemRequest request) {

        String email = authentication.getName();

        CartResponse response =
                cartService.addItem(email, request);

        return ResponseEntity.ok(response);
    }

    // 2. Get user's cart
    @GetMapping
    public ResponseEntity<CartResponse> getCart(
            Authentication authentication) {

        String email = authentication.getName();

        return ResponseEntity.ok(
                cartService.getCart(email)
        );
    }

    // 3. Update product quantity
    @PutMapping("/items/{productId}")
    public ResponseEntity<CartResponse> updateItem(
            Authentication authentication,
            @PathVariable Long productId,
            @Valid @RequestBody UpdateCartItemRequest request) {

        String email = authentication.getName();

        return ResponseEntity.ok(
                cartService.updateItem(
                        email,
                        productId,
                        request.quantity()
                )
        );
    }

    // 4. Remove a product
    @DeleteMapping("/items/{productId}")
    public ResponseEntity<Void> removeItem(
            Authentication authentication,
            @PathVariable Long productId) {

        String email = authentication.getName();

        cartService.removeItem(email, productId);

        return ResponseEntity.noContent().build();
    }

    // 5. Clear cart
    @DeleteMapping
    public ResponseEntity<Void> clearCart(
            Authentication authentication) {

        String email = authentication.getName();

        cartService.clearCart(email);

        return ResponseEntity.noContent().build();
    }
}
