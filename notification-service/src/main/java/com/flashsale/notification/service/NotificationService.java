package com.flashsale.notification.service;

import com.flashsale.events.OrderCancelled;
import com.flashsale.events.OrderCreated;
import com.flashsale.events.PaymentResult;
import com.flashsale.notification.entity.Notification;
import com.flashsale.notification.entity.NotificationStatus;
import com.flashsale.notification.entity.NotificationType;
import com.flashsale.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationSender sender;
    private final MessageComposer composer;

    @Value("${notification.delivery.max-attempts:3}")
    private int maxAttempts;

    @Value("${notification.delivery.retry-delay-seconds:10}")
    private long retryDelaySeconds;

    // ---------- one method per event type ----------

    public void onOrderCreated(OrderCreated event) {
        
        String details = "Order " + event.getOrderNumber() + ": " + event.getQuantity() + " x "
                + event.getProductName() + ", total " + event.getTotalAmount()
                + ". We are waiting for your payment to confirm it.";
        createAndSend(event.getEventId(), event.getUserId(), event.getUsername(),
                event.getOrderNumber(), NotificationType.ORDER_PLACED, details);
    }

    public void onPaymentResult(PaymentResult result) {
        if (result.isSuccess()) {
            createAndSend(result.getEventId(), result.getUserId(), result.getUsername(), result.getOrderNumber(),
                    NotificationType.PAYMENT_SUCCESS,
                    "Payment of " + result.getAmount() + " for order " + result.getOrderNumber()
                            + " was successful. Your order is confirmed.");
        } else {
            createAndSend(result.getEventId(), result.getUserId(), result.getUsername(), result.getOrderNumber(),
                    NotificationType.PAYMENT_FAILED,
                    "Payment for order " + result.getOrderNumber() + " failed (" + result.getFailureReason()
                            + "). The reserved item was released.");
        }
    }

    public void onOrderCancelled(OrderCancelled event) {
        createAndSend(event.getEventId(), event.getUserId(), event.getUsername(), event.getOrderNumber(),
                NotificationType.ORDER_CANCELLED,
                "Order " + event.getOrderNumber() + " was cancelled. Reason: " + event.getReason());
    }

    // ---------- core logic ----------

    private void createAndSend(String eventId, Long userId, String username, String orderNumber,
                               NotificationType type, String details) {
        // Idempotency check #1 (fast): did we already handle this event?
        if (notificationRepository.existsByEventId(eventId)) {
            log.info("Skipping duplicate event {}", eventId);
            return;
        }

        Notification notification = Notification.builder()
                .eventId(eventId)
                .userId(userId)
                .username(username)
                .orderNumber(orderNumber)
                .type(type)
                .message(composer.compose(type, details))
                .status(NotificationStatus.PENDING)
                .attempts(0)
                // if we crash right after saving, the retry job picks it up after this time
                .nextRetryAt(Instant.now().plusSeconds(retryDelaySeconds))
                .createdAt(Instant.now())
                .build();

        try {
            notification = notificationRepository.save(notification);
        } catch (DuplicateKeyException e) {
            // Idempotency check #2 (safe): the UNIQUE index caught a parallel duplicate.
            log.info("Skipping duplicate event {} (unique index)", eventId);
            return;
        }

        attemptDelivery(notification);
    }

    /** Called by the retry job for notifications that are still PENDING. */
    public void retry(Notification notification) {
        attemptDelivery(notification);
    }

    private void attemptDelivery(Notification notification) {
        notification.setAttempts(notification.getAttempts() + 1);
        try {
            sender.send(notification);
            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(Instant.now());
            notification.setLastError(null);
        } catch (Exception e) {
            notification.setLastError(e.getMessage());
            if (notification.getAttempts() >= maxAttempts) {
                notification.setStatus(NotificationStatus.FAILED);
                log.error("Notification {} FAILED permanently after {} attempts: {}",
                        notification.getId(), notification.getAttempts(), e.getMessage());
            } else {
                notification.setStatus(NotificationStatus.PENDING);
                // wait a bit longer after every failed attempt
                notification.setNextRetryAt(Instant.now().plusSeconds(retryDelaySeconds * notification.getAttempts()));
                log.warn("Notification {} attempt {} failed, will retry: {}",
                        notification.getId(), notification.getAttempts(), e.getMessage());
            }
        }
        notificationRepository.save(notification);
    }
}
