package com.flashsale.order.order;

import java.time.Instant;

public record OrderStatusHistoryResponse(OrderStatus fromStatus, OrderStatus toStatus, String reason, Instant createdAt) {

    public static OrderStatusHistoryResponse from(OrderStatusHistory h) {
        return new OrderStatusHistoryResponse(h.getFromStatus(), h.getToStatus(), h.getReason(), h.getCreatedAt());
    }
}
