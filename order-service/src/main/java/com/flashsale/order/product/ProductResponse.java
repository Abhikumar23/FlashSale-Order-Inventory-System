package com.flashsale.order.product;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        int totalStock,
        int availableStock,
        Instant saleStart,
        Instant saleEnd,
        int maxPerUser,
        SaleStatus status,
        boolean soldOut) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(),
                p.getTotalStock(), p.getAvailableStock(), p.getSaleStart(), p.getSaleEnd(),
                p.getMaxPerUser(), SaleStatus.of(p.getSaleStart(), p.getSaleEnd(), Instant.now()),
                p.getAvailableStock() == 0);
    }

    /** A cached copy may be a few seconds old, so recalculate UPCOMING/ONGOING/EXPIRED when reading it. */
    public ProductResponse refreshStatus() {
        return new ProductResponse(id, name, description, price, totalStock, availableStock,
                saleStart, saleEnd, maxPerUser, SaleStatus.of(saleStart, saleEnd, Instant.now()), soldOut);
    }
}
