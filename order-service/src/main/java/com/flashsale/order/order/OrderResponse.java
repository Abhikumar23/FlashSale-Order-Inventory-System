package com.flashsale.order.order;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        String orderNumber,
        Long productId,
        String productName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal totalAmount,
        OrderStatus status,
        PaymentStatus paymentStatus,
        String failureReason,
        Instant expiresAt,
        Instant createdAt,
        Instant updatedAt) {

    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getOrderNumber(), o.getProductId(), o.getProductName(), o.getQuantity(),
                o.getUnitPrice(), o.getTotalAmount(), o.getStatus(), o.getPaymentStatus(),
                o.getFailureReason(), o.getExpiresAt(), o.getCreatedAt(), o.getUpdatedAt());
    }
}
