package com.flashsale.order.product;

import java.time.Instant;

public enum SaleStatus {
    UPCOMING,
    ONGOING,
    EXPIRED;

    public static SaleStatus of(Instant start, Instant end, Instant now) {
        if (now.isBefore(start)) {
            return UPCOMING;
        }
        if (now.isAfter(end)) {
            return EXPIRED;
        }
        return ONGOING;
    }
}
