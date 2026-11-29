package com.flashsale.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published after an order is saved and stock is reserved.
 * eventId is unique per event so consumers can detect duplicates.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderCreated {
    private String eventId;
    private String orderNumber;
    private Long userId;
    private String username;
    private Long productId;
    private String productName;
    private int quantity;
    private BigDecimal totalAmount;
    private Instant createdAt;
}
