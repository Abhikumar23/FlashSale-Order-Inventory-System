package com.flashsale.order.inventory;

import com.flashsale.order.order.Order;
import com.flashsale.order.order.OrderRepository;
import com.flashsale.order.order.OrderStateService;
import com.flashsale.order.order.OrderStatus;
import com.flashsale.order.order.PaymentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;

/** Cancels unpaid orders whose payment deadline has passed and gives their stock back. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationExpiryService {

    private final OrderRepository orderRepository;
    private final OrderStateService orderStateService;
    private final TransactionTemplate transactionTemplate;

    /** Returns how many orders were expired in this run. */
    public int expireDueOrders() {
        List<Order> dueOrders = orderRepository
                .findTop100ByStatusAndExpiresAtBefore(OrderStatus.PENDING_PAYMENT, Instant.now());

        int expiredCount = 0;
        for (Order due : dueOrders) {
            try {
                Boolean expired = transactionTemplate.execute(status -> expireOne(due.getOrderNumber()));
                if (Boolean.TRUE.equals(expired)) {
                    expiredCount++;
                }
            } catch (Exception e) {
                // One bad order must not stop the others. It will be retried in the next run.
                log.error("Could not expire order {}", due.getOrderNumber(), e);
            }
        }
        if (expiredCount > 0) {
            log.info("Expired {} unpaid order(s) and released their stock", expiredCount);
        }
        return expiredCount;
    }

    private boolean expireOne(String orderNumber) {
        // Lock the order, then re-check: a payment may have arrived a millisecond ago.
        Order order = orderRepository.findByOrderNumberForUpdate(orderNumber).orElse(null);
        if (order == null
                || order.getStatus() != OrderStatus.PENDING_PAYMENT
                || order.getExpiresAt().isAfter(Instant.now())) {
            return false;
        }
        orderStateService.markCancelled(order, OrderStatus.EXPIRED, PaymentStatus.NOT_PAID,
                "Payment was not completed in time");
        return true;
    }
}
