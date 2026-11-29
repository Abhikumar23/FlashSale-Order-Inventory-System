package com.flashsale.order.order;

import com.flashsale.events.OrderCancelled;
import com.flashsale.events.Topics;
import com.flashsale.order.inventory.InventoryService;
import com.flashsale.order.messaging.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderStateService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final InventoryService inventoryService;
    private final OutboxService outboxService;

    /** Payment succeeded: the reserved stock becomes sold stock. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void markConfirmed(Order order) {
        OrderStatus old = order.getStatus();
        order.setStatus(OrderStatus.CONFIRMED);
        order.setPaymentStatus(PaymentStatus.PAID);
        orderRepository.save(order);

        inventoryService.confirmReservation(order.getId());
        addHistory(order.getId(), old, OrderStatus.CONFIRMED, "Payment successful");
    }

    /** Payment failed or order expired: give the reserved stock back and tell the user. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void markCancelled(Order order, OrderStatus newStatus, PaymentStatus paymentStatus, String reason) {
        OrderStatus old = order.getStatus();
        order.setStatus(newStatus);
        order.setPaymentStatus(paymentStatus);
        order.setFailureReason(reason);
        orderRepository.save(order);

        inventoryService.releaseReservation(order.getId());
        addHistory(order.getId(), old, newStatus, reason);

        outboxService.save(Topics.ORDER_CANCELLED, order.getOrderNumber(), OrderCancelled.builder()
                .eventId(UUID.randomUUID().toString())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUserId())
                .username(order.getUsername())
                .reason(reason)
                .cancelledAt(Instant.now())
                .build());
    }

    /**
     * A successful payment arrived for an order that is already CANCELLED or EXPIRED.
     * We must NOT confirm it (the stock may already belong to someone else).
     * We only flag it so the money can be refunded.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void markLatePayment(Order order) {
        if (order.getPaymentStatus() == PaymentStatus.REFUND_REQUIRED) {
            return;
        }
        order.setPaymentStatus(PaymentStatus.REFUND_REQUIRED);
        orderRepository.save(order);
        addHistory(order.getId(), order.getStatus(), order.getStatus(),
                "Late payment received after order was " + order.getStatus() + " - refund required");
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void addHistory(Long orderId, OrderStatus from, OrderStatus to, String reason) {
        historyRepository.save(OrderStatusHistory.builder()
                .orderId(orderId)
                .fromStatus(from)
                .toStatus(to)
                .reason(reason)
                .build());
    }
}
