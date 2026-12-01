
package com.amazonclone.order_management.service;

import com.amazonclone.order_management.dto.AddCartItemRequest;
import com.amazonclone.order_management.dto.CartItemResponse;
import com.amazonclone.order_management.dto.CartResponse;
import com.amazonclone.order_management.entity.Cart;
import com.amazonclone.order_management.entity.CartItem;
import com.amazonclone.order_management.entity.Inventory;
import com.amazonclone.order_management.entity.Product;
import com.amazonclone.order_management.entity.User;

import com.amazonclone.order_management.exception.InsufficientInventoryException;
import com.amazonclone.order_management.exception.InvalidOperationException;
import com.amazonclone.order_management.exception.ResourceNotFoundException;

import com.amazonclone.order_management.repository.CartRepository;
import com.amazonclone.order_management.repository.ProductRepository;
import com.amazonclone.order_management.repository.UserRepository;
import com.amazonclone.order_management.repository.InventoryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final InventoryRepository inventoryRepository;

    public CartService(
            CartRepository cartRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            InventoryRepository inventoryRepository) {

        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.inventoryRepository = inventoryRepository;
    }

    // Get existing cart or create a new cart
    private Cart getOrCreateCart(String email) {

        return cartRepository.findByUserEmail(email)
                .orElseGet(() -> {

                    User user = userRepository.findByEmail(email)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "User not found with email: " + email
                                    )
                            );

                    return cartRepository.save(new Cart(user));
                });
    }

    // Validate inventory availability
    private void validateInventory(
            Long productId,
            int requestedQuantity) {

        Inventory inventory = inventoryRepository
                .findByProductId(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Inventory not found for product id: " + productId
                        )
                );

        if (inventory.getAvailableQuantity() < requestedQuantity) {
            throw new InsufficientInventoryException(
                    "Only " + inventory.getAvailableQuantity()
                            + " units are currently available for product id: "
                            + productId
            );
        }
    }

    // 1. Add product to cart
    @Transactional
    public CartResponse addItem(
            String email,
            AddCartItemRequest request) {

        if (request.quantity() < 1) {
            throw new InvalidOperationException(
                    "Quantity must be at least 1"
            );
        }

        Cart cart = getOrCreateCart(email);

        Product product = productRepository
                .findById(request.productId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: " + request.productId()
                        )
                );

        CartItem existingItem = cart.getItems().stream()
                .filter(item ->
                        item.getProduct().getId().equals(product.getId())
                )
                .findFirst()
                .orElse(null);

        int newQuantity = request.quantity();

        if (existingItem != null) {
            newQuantity += existingItem.getQuantity();
        }

        // Validate the final cart quantity, not just the increment.
        validateInventory(product.getId(), newQuantity);

        if (existingItem != null) {
            existingItem.setQuantity(newQuantity);
        } else {
            CartItem newItem = new CartItem(
                    product,
                    request.quantity()
            );

            cart.addItem(newItem);
        }

        cartRepository.save(cart);

        return mapToResponse(cart);
    }

    // 2. Get authenticated user's cart
    @Transactional(readOnly = true)
    public CartResponse getCart(String email) {

        Cart cart = cartRepository.findWithItemsByUserEmail(email)
                .orElse(null);

        if (cart == null) {
            return new CartResponse(
                    null,
                    List.of(),
                    BigDecimal.ZERO
            );
        }

        return mapToResponse(cart);
    }

    // 3. Update product quantity
    @Transactional
    public CartResponse updateItem(
            String email,
            Long productId,
            int quantity) {

        if (quantity < 1) {
            throw new InvalidOperationException(
                    "Quantity must be at least 1"
            );
        }

        Cart cart = cartRepository.findWithItemsByUserEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Cart not found for user: " + email
                        )
                );

        CartItem item = cart.getItems().stream()
                .filter(cartItem ->
                        cartItem.getProduct().getId().equals(productId)
                )
                .findFirst()
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found in cart: " + productId
                        )
                );

        validateInventory(productId, quantity);

        item.setQuantity(quantity);

        cartRepository.save(cart);

        return mapToResponse(cart);
    }

    // 4. Remove a product from cart
    @Transactional
    public void removeItem(String email, Long productId) {

        Cart cart = cartRepository.findWithItemsByUserEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Cart not found for user: " + email
                        )
                );

        CartItem item = cart.getItems().stream()
                .filter(cartItem ->
                        cartItem.getProduct().getId().equals(productId)
                )
                .findFirst()
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found in cart: " + productId
                        )
                );

        cart.removeItem(item);

        cartRepository.save(cart);
    }

    // 5. Clear entire cart
    @Transactional
    public void clearCart(String email) {

        Cart cart = cartRepository.findWithItemsByUserEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Cart not found for user: " + email
                        )
                );

        cart.clearItems();

        cartRepository.save(cart);
    }

    // Convert Cart entity into CartResponse DTO
    private CartResponse mapToResponse(Cart cart) {

        List<CartItemResponse> itemResponses =
                cart.getItems().stream()
                        .map(item -> {

                            BigDecimal unitPrice = item.getProduct().getPrice();

                            BigDecimal lineTotal = unitPrice.multiply(
                                    BigDecimal.valueOf(item.getQuantity())
                            );

                            return new CartItemResponse(
                                    item.getProduct().getId(),
                                    item.getProduct().getName(),
                                    unitPrice,
                                    item.getQuantity(),
                                    lineTotal
                            );
                        })
                        .toList();

        BigDecimal subtotal = itemResponses.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(
                cart.getId(),
                itemResponses,
                subtotal
        );
    }
}
