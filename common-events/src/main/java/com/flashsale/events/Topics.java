package com.flashsale.events;


public final class Topics {

    private Topics() {
    }

    /** Order Service -> Notification Service : "your order is placed" */
    public static final String ORDER_CREATED = "order.created";

    /** Order Service -> Payment Service : "please charge this order" */
    public static final String PAYMENT_REQUESTED = "payment.requested";

    /** Payment Service -> Order Service + Notification Service : success or failure */
    public static final String PAYMENT_RESULT = "payment.result";

    /** Order Service -> Notification Service : order cancelled or expired */
    public static final String ORDER_CANCELLED = "order.cancelled";
}
