
package com.amazonclone.order_management.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long orderId,
        String status,
        String shippingAddress,
        List<OrderItemResponse> items,
        BigDecimal totalAmount,
        Instant createdAt
) {
}
