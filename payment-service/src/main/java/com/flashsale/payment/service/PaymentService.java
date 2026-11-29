package com.flashsale.payment.service;

import com.flashsale.events.PaymentRequested;
import com.flashsale.payment.entity.Payment;
import com.flashsale.payment.entity.PaymentStatus;
import com.flashsale.payment.repository.PaymentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

@Slf4j
@Service
public class PaymentService {

    private static final List<String> FAILURE_REASONS =
            List.of("Insufficient balance", "Card declined by bank", "Bank timeout");

    private final PaymentRepository paymentRepository;
    private final String forceResult;
    private final double successRate;
    private final long delayMs;
    private final Random random = new Random();

    public PaymentService(PaymentRepository paymentRepository,
                          @Value("${payment.simulation.force-result:RANDOM}") String forceResult,
                          @Value("${payment.simulation.success-rate:0.8}") double successRate,
                          @Value("${payment.simulation.delay-ms:300}") long delayMs) {
        this.paymentRepository = paymentRepository;
        this.forceResult = forceResult;
        this.successRate = successRate;
        this.delayMs = delayMs;
    }

    /**
     * Idempotent: if this order already has a payment, return it and do NOT charge again.
     *
     * Two copies of the same request at the same moment? Both may pass the check below,
     * but the UNIQUE(order_number) column lets only one INSERT win. The other one throws an
     * exception, Kafka retries it, and the retry finds the existing payment.
     */
    public Payment process(PaymentRequested request) {
        
        Optional<Payment> existing = paymentRepository.findByOrderNumber(request.getOrderNumber());
        if (existing.isPresent()) {
            log.info("Payment for order {} already exists ({}), not charging again",
                    request.getOrderNumber(), existing.get().getStatus());
            return existing.get();
        }

        simulateBankDelay();
        boolean success = decideResult();

        Payment payment = Payment.builder()
                .paymentId("PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase())
                .eventId(UUID.randomUUID().toString())
                .orderNumber(request.getOrderNumber())
                .userId(request.getUserId())
                .username(request.getUsername())
                .amount(request.getAmount())
                .status(success ? PaymentStatus.SUCCESS : PaymentStatus.FAILED)
                .failureReason(success ? null : FAILURE_REASONS.get(random.nextInt(FAILURE_REASONS.size())))
                .build();

        Payment saved = paymentRepository.save(payment);
        log.info("Payment {} for order {}: {}", saved.getPaymentId(), saved.getOrderNumber(), saved.getStatus());
        return saved;
    }

    private boolean decideResult() {
        if ("SUCCESS".equalsIgnoreCase(forceResult)) {
            return true;
        }
        if ("FAILURE".equalsIgnoreCase(forceResult)) {
            return false;
        }
        return random.nextDouble() < successRate;
    }

    private void simulateBankDelay() {
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
