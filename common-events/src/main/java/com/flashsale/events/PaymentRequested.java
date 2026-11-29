package com.flashsale.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/** Asks the Payment Service to charge the customer for one order. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRequested {
    private String eventId;
    private String orderNumber;
    private Long userId;
    private String username;
    private BigDecimal amount;
    private Instant requestedAt;
}
