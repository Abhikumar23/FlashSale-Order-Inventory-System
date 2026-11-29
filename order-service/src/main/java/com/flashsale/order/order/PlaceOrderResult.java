package com.flashsale.order.order;

/** replayed = true means "this idempotency key was already used, here is the original order". */
public record PlaceOrderResult(Order order, boolean replayed) {
}
