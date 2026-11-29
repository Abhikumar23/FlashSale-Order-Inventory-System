package com.flashsale.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Published when an order is cancelled (payment failed) or expired (not paid in time). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderCancelled {
    private String eventId;
    private String orderNumber;
    private Long userId;
    private String username;
    private String reason;
    private Instant cancelledAt;
}
