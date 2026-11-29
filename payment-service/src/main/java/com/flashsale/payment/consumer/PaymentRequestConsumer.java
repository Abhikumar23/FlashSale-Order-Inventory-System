package com.flashsale.payment.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.events.PaymentRequested;
import com.flashsale.events.Topics;
import com.flashsale.payment.entity.Payment;
import com.flashsale.payment.publisher.PaymentResultPublisher;
import com.flashsale.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentRequestConsumer {

    private final ObjectMapper objectMapper;
    private final PaymentService paymentService;
    private final PaymentResultPublisher publisher;

    @KafkaListener(topics = Topics.PAYMENT_REQUESTED, groupId = "payment-service")
    public void onPaymentRequested(String message) throws JsonProcessingException {
        PaymentRequested request = objectMapper.readValue(message, PaymentRequested.class);
        log.info("Payment requested for order {} amount {}", request.getOrderNumber(), request.getAmount());

        Payment payment = paymentService.process(request);
        publisher.publish(payment);
    }
}
