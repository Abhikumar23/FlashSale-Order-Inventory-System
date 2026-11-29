package com.flashsale.order.inventory;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class ReservationExpiryJob {

    private final ReservationExpiryService expiryService;

    @Scheduled(fixedDelayString = "${app.expiry.check-interval-ms:30000}", initialDelay = 15000)
    public void run() {
        expiryService.expireDueOrders();
    }
}
