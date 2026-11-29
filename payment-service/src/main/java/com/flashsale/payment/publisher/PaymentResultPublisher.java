package com.flashsale.payment.publisher;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.events.PaymentResult;
import com.flashsale.events.Topics;
import com.flashsale.payment.entity.Payment;
import com.flashsale.payment.entity.PaymentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentResultPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Throws an exception if Kafka does not confirm the message. The consumer then retries the whole
     * request; the payment already exists, so we just publish the same result again.
     */
    public void publish(Payment payment) {
        try {
            PaymentResult result = PaymentResult.builder()
                    .eventId(payment.getEventId())
                    .orderNumber(payment.getOrderNumber())
                    .userId(payment.getUserId())
                    .username(payment.getUsername())
                    .paymentId(payment.getPaymentId())
                    .success(payment.getStatus() == PaymentStatus.SUCCESS)
                    .failureReason(payment.getFailureReason())
                    .amount(payment.getAmount())
                    .processedAt(Instant.now())
                    .build();

            kafkaTemplate.send(Topics.PAYMENT_RESULT, payment.getOrderNumber(),
                    objectMapper.writeValueAsString(result)).get(5, TimeUnit.SECONDS);
            log.info("Published payment result for order {} (success={})", result.getOrderNumber(), result.isSuccess());
        } catch (Exception e) {
            throw new IllegalStateException("Could not publish payment result for " + payment.getOrderNumber(), e);
        }
    }
}
