package com.flashsale.order.order;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity(name = "CustomerOrder")   // 'Order' is an SQL keyword, so JPQL uses CustomerOrder
@Table(name = "orders",
        uniqueConstraints = @UniqueConstraint(name = "uk_orders_user_idem", columnNames = {"user_id", "idempotency_key"}),
        indexes = {
                @Index(name = "idx_orders_status_expires", columnList = "status, expires_at"),
                @Index(name = "idx_orders_user", columnList = "user_id")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Public order id shown to users, e.g. FS-3F9A1C22B7D0 */
    @Column(name = "order_number", nullable = false, unique = true, length = 30)
    private String orderNumber;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(nullable = false)
    private String productName;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus paymentStatus;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    private String failureReason;

    /** If still unpaid after this time, the reservation is released. */
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    private Instant createdAt;
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
