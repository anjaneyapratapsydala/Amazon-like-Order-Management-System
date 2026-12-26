
package com.amazonclone.order_management.service;

import com.amazonclone.order_management.dto.CheckoutRequest;
import com.amazonclone.order_management.dto.OrderItemResponse;
import com.amazonclone.order_management.dto.OrderResponse;

import com.amazonclone.order_management.entity.*;

import com.amazonclone.order_management.exception.InvalidOperationException;
import com.amazonclone.order_management.exception.ResourceNotFoundException;

import com.amazonclone.order_management.repository.CartRepository;
import com.amazonclone.order_management.repository.InventoryRepository;
import com.amazonclone.order_management.repository.OrderRepository;
import com.amazonclone.order_management.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class OrderService {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final InventoryService inventoryService;
    private final InventoryRepository inventoryRepository;

    public OrderService(
            CartRepository cartRepository,
            OrderRepository orderRepository,
            UserRepository userRepository,
            InventoryService inventoryService,
            InventoryRepository inventoryRepository) {

        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.inventoryService = inventoryService;
        this.inventoryRepository = inventoryRepository;
    }

    // Checkout: convert cart into an order
    @Transactional
    public OrderResponse checkout(
            String email,
            CheckoutRequest request) {

        // 1. Find the authenticated user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with email: " + email
                        )
                );

        // 2. Retrieve the user's cart and its products
        Cart cart = cartRepository.findWithItemsByUserEmailForUpdate(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Cart not found for user: " + email
                        )
                );

        // 3. Validate that cart is not empty
        if (cart.getItems().isEmpty()) {
            throw new InvalidOperationException(
                    "Cannot checkout with an empty cart"
            );
        }

        // 4. Create a new order
        Order order = new Order(
                user,
                request.shippingAddress()
        );

        BigDecimal totalAmount = BigDecimal.ZERO;

        // 5. Process each cart item
        for (CartItem cartItem : cart.getItems()) {

            Product product = cartItem.getProduct();

            int quantity = cartItem.getQuantity();

            if (quantity < 1) {
                throw new InvalidOperationException(
                        "Invalid quantity for product id: "
                                + product.getId()
                );
            }

            // 6. Reserve inventory using Step 6 implementation
            inventoryService.reserveInventory(
                    product.getId(),
                    quantity
            );

            // 7. Capture price snapshot
            BigDecimal unitPrice = product.getPrice();

            BigDecimal lineTotal = unitPrice.multiply(
                    BigDecimal.valueOf(quantity)
            );

            // 8. Create OrderItem
            OrderItem orderItem = new OrderItem(
                    product,
                    product.getName(),
                    unitPrice,
                    quantity,
                    lineTotal
            );

            order.addItem(orderItem);

            // 9. Calculate total
            totalAmount = totalAmount.add(lineTotal);
        }

        // 10. Set final order amount
        order.setTotalAmount(totalAmount);

        // 11. Save order and all its items
        Order savedOrder = orderRepository.save(order);

        // 12. Clear cart within the same transaction
        cart.clearItems();

        cartRepository.save(cart);

        // 13. Return response
        return mapToResponse(savedOrder);
    }

    // Get all orders belonging to authenticated user
    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(String email) {

        List<Order> orders =
                orderRepository.findByUserEmailOrderByCreatedAtDesc(email);

        return orders.stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get a specific order belonging to authenticated user
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(
            Long orderId,
            String email) {

        Order order = orderRepository
                .findByIdAndUserEmail(orderId, email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with id: " + orderId
                        )
                );

        return mapToResponse(order);
    }

    @Transactional
    public void cancelOrder(Long orderId, String userEmail){

        Order order = getOrderForUpdate(orderId,userEmail);

        OrderStatus currentStatus = order.getStatus();

        if(currentStatus !=OrderStatus.PENDING_PAYMENT && currentStatus!=OrderStatus.CONFIRMED){
            throw new InvalidOperationException(
                    "This order cannot be Cancelled"
            );
        }

        for(OrderItem item: order.getItems()){
            Long productId = item.getProduct().getId();

            int quantity = item.getQuantity();

            inventoryService.releaseReservation(
                    productId,
                    quantity
            );
        }

        order.cancelOrder();
        orderRepository.save(order);

    }

    @Transactional
    public void confirmReservation(
            Long productId,
            int requestedQuantity) {

        Inventory inventory = inventoryRepository
                .findByProductIdForUpdate(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Inventory not found for product id: " + productId
                        )
                );

        if (requestedQuantity < 1 ||
                inventory.getReservedQuantity() < requestedQuantity) {

            throw new InvalidOperationException(
                    "Insufficient reserved inventory for product id: "
                            + productId
            );
        }

        inventory.setQuantity(
                inventory.getQuantity() - requestedQuantity
        );

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - requestedQuantity
        );
    }


    @Transactional
    public void releaseReservation(
            Long productId,
            int requestedQuantity) {

        Inventory inventory = inventoryRepository
                .findByProductIdForUpdate(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Inventory not found for product id: " + productId
                        )
                );

        if (requestedQuantity < 1 ||
                inventory.getReservedQuantity() < requestedQuantity) {

            throw new InvalidOperationException(
                    "Invalid inventory release for product id: "
                            + productId
            );
        }

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - requestedQuantity
        );
    }
    // Convert entity to response DTO
    private OrderResponse mapToResponse(Order order) {

        List<OrderItemResponse> itemResponses =
                order.getItems().stream()
                        .map(item -> new OrderItemResponse(
                                item.getProduct().getId(),
                                item.getProductName(),
                                item.getUnitPrice(),
                                item.getQuantity(),
                                item.getLineTotal()
                        ))
                        .toList();

        return new OrderResponse(
                order.getId(),
                order.getStatus().name(),
                order.getShippingAddress(),
                itemResponses,
                order.getTotalAmount(),
                order.getCreatedAt()
        );
    }

    private Order getOrderForUpdate(Long orderId, String userEmail){
        return orderRepository
                .findByIdAndUserEmailForUpdate(
                        orderId,userEmail
                )
                .orElseThrow(()->
            new ResourceNotFoundException(
                    "order not found"
            )
        );
    }

    @Transactional
    public void startProcessing(Long orderId){
        Order order = orderRepository
                .findByIdForUpdate(
                        orderId
                )
                .orElseThrow(()->
                    new ResourceNotFoundException(
                            "Order not found"
                    )
                );

        order.startProcessing();
        orderRepository.save(order);
    }

    @Transactional
    public void shipOrder(Long orderId){
        Order order = orderRepository
                                .findByIdForUpdate(orderId)
                                    .orElseThrow(()->
                                            new ResourceNotFoundException(
                                                    "Order not found"
                                            ));

        order.shipOrder();
        orderRepository.save(order);
    }

    @Transactional
    public void deliverOrder(Long orderId){
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(()->
                    new ResourceNotFoundException(
                            "Order not found"
                    )
                );

        order.deliverOrder();
        orderRepository.save(order);
    }


}
