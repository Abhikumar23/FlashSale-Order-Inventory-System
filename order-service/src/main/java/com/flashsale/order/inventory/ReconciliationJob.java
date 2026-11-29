package com.flashsale.order.inventory;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class ReconciliationJob {

    private final InventoryReconciliationService reconciliationService;

    @Scheduled(fixedDelayString = "${app.reconciliation.interval-ms:60000}", initialDelay = 60000)
    public void run() {
        reconciliationService.checkAll().stream()
                .filter(report -> !report.consistent())
                .forEach(report -> log.error("STOCK MISMATCH for product {} ({}): total={}, available={}, reserved={}, sold={}",
                        report.productId(), report.productName(), report.totalStock(),
                        report.availableStock(), report.reservedUnits(), report.soldUnits()));
    }
}
