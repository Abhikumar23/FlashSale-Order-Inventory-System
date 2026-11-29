package com.flashsale.order.inventory;

public record ReconcileReport(
        Long productId,
        String productName,
        int totalStock,
        int availableStock,
        long reservedUnits,
        long soldUnits,
        boolean consistent) {
}
