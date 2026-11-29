package com.flashsale.order.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.events.PaymentResult;
import com.flashsale.events.Topics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentResultConsumer {

    private final ObjectMapper objectMapper;
    private final PaymentResultHandler paymentResultHandler;

    @KafkaListener(topics = Topics.PAYMENT_RESULT, groupId = "order-service")
    public void onPaymentResult(String message) throws JsonProcessingException {
        PaymentResult result = objectMapper.readValue(message, PaymentResult.class);
        log.info("Received payment result for order {} (success={})", result.getOrderNumber(), result.isSuccess());
        paymentResultHandler.handle(result);
    }
}
