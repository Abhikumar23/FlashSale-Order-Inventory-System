package com.flashsale.notification.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.events.OrderCancelled;
import com.flashsale.events.OrderCreated;
import com.flashsale.events.PaymentResult;
import com.flashsale.events.Topics;
import com.flashsale.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Listens to 3 topics and turns each event into a notification. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationConsumer {

    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @KafkaListener(topics = Topics.ORDER_CREATED, groupId = "notification-service")
    public void onOrderCreated(String message) throws JsonProcessingException {
        notificationService.onOrderCreated(objectMapper.readValue(message, OrderCreated.class));
    }

    @KafkaListener(topics = Topics.PAYMENT_RESULT, groupId = "notification-service")
    public void onPaymentResult(String message) throws JsonProcessingException {
        notificationService.onPaymentResult(objectMapper.readValue(message, PaymentResult.class));
    }

    @KafkaListener(topics = Topics.ORDER_CANCELLED, groupId = "notification-service")
    public void onOrderCancelled(String message) throws JsonProcessingException {
        notificationService.onOrderCancelled(objectMapper.readValue(message, OrderCancelled.class));
    }
}
