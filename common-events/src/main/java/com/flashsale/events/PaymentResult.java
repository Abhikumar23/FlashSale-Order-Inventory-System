package com.flashsale.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/** Result of the (simulated) payment: success = true or false. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResult {
    private String eventId;
    private String orderNumber;
    private Long userId;
    private String username;
    private String paymentId;
    private boolean success;
    private String failureReason;
    private BigDecimal amount;
    private Instant processedAt;
}
