package com.flashsale.payment.service;

import com.flashsale.events.PaymentRequested;
import com.flashsale.payment.entity.Payment;
import com.flashsale.payment.entity.PaymentStatus;
import com.flashsale.payment.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    private PaymentRequested request(String orderNumber) {
        return PaymentRequested.builder()
                .eventId("evt-1")
                .orderNumber(orderNumber)
                .userId(7L)
                .username("abhi")
                .amount(new BigDecimal("500.00"))
                .build();
    }

    @Test
    void forcedSuccess_createsSuccessfulPayment() {
        PaymentService service = new PaymentService(paymentRepository, "SUCCESS", 0.8, 0);
        when(paymentRepository.findByOrderNumber("FS-1")).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment payment = service.process(request("FS-1"));

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(payment.getFailureReason()).isNull();
        assertThat(payment.getEventId()).isNotBlank();
    }

    @Test
    void forcedFailure_createsFailedPaymentWithReason() {
        PaymentService service = new PaymentService(paymentRepository, "FAILURE", 0.8, 0);
        when(paymentRepository.findByOrderNumber("FS-2")).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment payment = service.process(request("FS-2"));

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(payment.getFailureReason()).isNotBlank();
    }

    @Test
    void duplicateRequest_returnsExistingPayment_andDoesNotChargeAgain() {
        PaymentService service = new PaymentService(paymentRepository, "SUCCESS", 0.8, 0);
        Payment existing = Payment.builder()
                .paymentId("PAY-OLD")
                .eventId("evt-old")
                .orderNumber("FS-3")
                .status(PaymentStatus.FAILED)
                .build();
        when(paymentRepository.findByOrderNumber("FS-3")).thenReturn(Optional.of(existing));

        Payment payment = service.process(request("FS-3"));

        assertThat(payment).isSameAs(existing);
        verify(paymentRepository, never()).save(any(Payment.class));
    }
}
