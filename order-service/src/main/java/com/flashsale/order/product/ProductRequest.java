package com.flashsale.order.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductRequest(
        @NotBlank String name,
        String description,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        @Min(1) int totalStock,
        @NotNull Instant saleStart,
        @NotNull Instant saleEnd,
        @Min(1) int maxPerUser) {
}
