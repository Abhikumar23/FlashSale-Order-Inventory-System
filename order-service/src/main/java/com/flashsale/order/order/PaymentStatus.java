package com.flashsale.order.order;

public enum PaymentStatus {
    PENDING,
    PAID,
    FAILED,
    NOT_PAID,          // order expired before any payment
    REFUND_REQUIRED    // payment arrived AFTER the order was cancelled/expired
}
