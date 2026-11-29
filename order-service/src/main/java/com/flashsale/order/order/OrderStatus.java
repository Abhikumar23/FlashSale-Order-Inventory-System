package com.flashsale.order.order;

public enum OrderStatus {
    PENDING_PAYMENT,   // stock reserved, waiting for payment
    CONFIRMED,         // payment succeeded, stock is sold
    CANCELLED,         // payment failed, stock released
    EXPIRED            // not paid in time, stock released
}
