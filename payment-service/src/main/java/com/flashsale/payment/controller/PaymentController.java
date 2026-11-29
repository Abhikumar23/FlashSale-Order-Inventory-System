package com.flashsale.payment.controller;

import com.flashsale.payment.entity.Payment;
import com.flashsale.payment.entity.PaymentStatus;
import com.flashsale.payment.repository.PaymentRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Check the payment of an order")
public class PaymentController {

    private final PaymentRepository paymentRepository;

    public record PaymentResponse(String paymentId, String orderNumber, BigDecimal amount,
                                  PaymentStatus status, String failureReason, Instant createdAt) {
        static PaymentResponse from(Payment p) {
            return new PaymentResponse(p.getPaymentId(), p.getOrderNumber(), p.getAmount(),
                    p.getStatus(), p.getFailureReason(), p.getCreatedAt());
        }
    }

    /** In a real system this service would sit behind an API gateway with authentication. */
    @GetMapping("/order/{orderNumber}")
    public PaymentResponse getByOrder(@PathVariable String orderNumber) {
        return paymentRepository.findByOrderNumber(orderNumber)
                .map(PaymentResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No payment found for order " + orderNumber));
    }
}
