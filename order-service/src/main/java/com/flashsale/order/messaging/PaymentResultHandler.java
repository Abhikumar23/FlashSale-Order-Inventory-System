package com.flashsale.order.messaging;

import com.flashsale.events.PaymentResult;
import com.flashsale.order.order.Order;
import com.flashsale.order.order.OrderRepository;
import com.flashsale.order.order.OrderStateService;
import com.flashsale.order.order.OrderStatus;
import com.flashsale.order.order.PaymentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentResultHandler {

    private final ProcessedEventRepository processedEventRepository;
    private final OrderRepository orderRepository;
    private final OrderStateService orderStateService;

    @Transactional
    public void handle(PaymentResult result) {
        // 1. Duplicate check. If two copies arrive at the same time, the PRIMARY KEY makes one of them fail,
        //    its transaction rolls back, Kafka retries it, and then it is skipped here.
        if (processedEventRepository.existsById(result.getEventId())) {
            log.info("Skipping duplicate payment event {}", result.getEventId());
            return;
        }
        processedEventRepository.saveAndFlush(new ProcessedEvent(result.getEventId(), Instant.now()));

        // 2. Lock the order row so the expiry job cannot change it at the same time.
        Order order = orderRepository.findByOrderNumberForUpdate(result.getOrderNumber()).orElse(null);
        if (order == null) {
            log.warn("Payment result for unknown order {}", result.getOrderNumber());
            return;
        }

        // 3. Already finished? Then decide carefully.
        if (order.getStatus() == OrderStatus.CONFIRMED) {
            return;   // already paid, nothing to do
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            // CANCELLED or EXPIRED. A late SUCCESS must not bring the order back.
            if (result.isSuccess()) {
                log.warn("Late payment for {} order {} -> marking REFUND_REQUIRED",
                        order.getStatus(), order.getOrderNumber());
                orderStateService.markLatePayment(order);
            }
            return;
        }

        // 4. Normal case: order is waiting for payment.
        if (result.isSuccess()) {
            orderStateService.markConfirmed(order);
            log.info("Order {} confirmed", order.getOrderNumber());
        } else {
            String reason = "Payment failed: " + (result.getFailureReason() == null ? "unknown" : result.getFailureReason());
            orderStateService.markCancelled(order, OrderStatus.CANCELLED, PaymentStatus.FAILED, reason);
            log.info("Order {} cancelled, stock released", order.getOrderNumber());
        }
    }
}
