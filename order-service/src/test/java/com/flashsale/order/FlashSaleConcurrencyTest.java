package com.flashsale.order;

import com.flashsale.events.PaymentResult;
import com.flashsale.order.common.ApiException;
import com.flashsale.order.inventory.InventoryReconciliationService;
import com.flashsale.order.inventory.ReconcileReport;
import com.flashsale.order.inventory.ReservationExpiryService;
import com.flashsale.order.messaging.PaymentResultHandler;
import com.flashsale.order.order.*;
import com.flashsale.order.product.Product;
import com.flashsale.order.product.ProductRepository;
import com.flashsale.order.security.AuthUser;
import com.flashsale.order.security.Role;
import com.flashsale.order.security.User;
import com.flashsale.order.security.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Integration tests against a REAL MySQL (started by Testcontainers - Docker must be running).
 * They prove the guarantees of the project: no overselling, idempotency, stock release, expiry.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class FlashSaleConcurrencyTest {

    @Container
    @ServiceConnection
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");

    @Autowired private OrderService orderService;
    @Autowired private ProductRepository productRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private PaymentResultHandler paymentResultHandler;
    @Autowired private ReservationExpiryService expiryService;
    @Autowired private InventoryReconciliationService reconciliationService;

    // ------------------------------------------------------------------
    // 1. The main promise: 1000 buyers, 100 phones -> exactly 100 orders
    // ------------------------------------------------------------------
    @Test
    void thousandBuyersForHundredPhones_neverOversells() throws Exception {
        Product product = createProduct(100, 1);
        List<AuthUser> buyers = createUsers(1000);

        ExecutorService pool = Executors.newFixedThreadPool(50);
        CountDownLatch startSignal = new CountDownLatch(1);   // everybody starts at the same moment
        AtomicInteger success = new AtomicInteger();
        AtomicInteger soldOut = new AtomicInteger();
        AtomicInteger unexpected = new AtomicInteger();

        List<Future<?>> futures = new ArrayList<>();
        for (AuthUser buyer : buyers) {
            futures.add(pool.submit(() -> {
                try {
                    startSignal.await();
                    orderService.placeOrder(buyer, request(product, 1), UUID.randomUUID().toString());
                    success.incrementAndGet();
                } catch (ApiException e) {
                    if ("OUT_OF_STOCK".equals(e.getCode())) {
                        soldOut.incrementAndGet();
                    } else {
                        unexpected.incrementAndGet();
                    }
                } catch (Exception e) {
                    unexpected.incrementAndGet();
                }
            }));
        }
        startSignal.countDown();
        for (Future<?> future : futures) {
            future.get(120, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(success.get()).isEqualTo(100);
        assertThat(soldOut.get()).isEqualTo(900);
        assertThat(unexpected.get()).isZero();

        ReconcileReport report = reconciliationService.check(product.getId());
        assertThat(report.availableStock()).isZero();
        assertThat(report.reservedUnits()).isEqualTo(100);
        assertThat(report.consistent()).isTrue();
    }

    // ------------------------------------------------------------------
    // 2. Same Idempotency-Key sent 10 times at once -> only ONE order
    // ------------------------------------------------------------------
    @Test
    void sameIdempotencyKeySentConcurrently_createsOnlyOneOrder() throws Exception {
        Product product = createProduct(10, 5);
        AuthUser buyer = createUsers(1).get(0);
        String key = UUID.randomUUID().toString();

        ExecutorService pool = Executors.newFixedThreadPool(10);
        List<Future<PlaceOrderResult>> futures = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            futures.add(pool.submit(() -> orderService.placeOrder(buyer, request(product, 1), key)));
        }

        Set<String> orderNumbers = new HashSet<>();
        int replayed = 0;
        for (Future<PlaceOrderResult> future : futures) {
            PlaceOrderResult result = future.get(30, TimeUnit.SECONDS);
            orderNumbers.add(result.order().getOrderNumber());
            if (result.replayed()) {
                replayed++;
            }
        }
        pool.shutdown();

        assertThat(orderNumbers).hasSize(1);
        assertThat(replayed).isEqualTo(9);
        assertThat(stockOf(product)).isEqualTo(9);   // stock reduced only once
    }

    // ------------------------------------------------------------------
    // 3. Payment failure gives stock back - and a duplicate event does not give it back twice
    // ------------------------------------------------------------------
    @Test
    void paymentFailure_releasesStockOnlyOnce() {
        Product product = createProduct(5, 2);
        AuthUser buyer = createUsers(1).get(0);
        Order order = orderService.placeOrder(buyer, request(product, 2), UUID.randomUUID().toString()).order();
        assertThat(stockOf(product)).isEqualTo(3);

        PaymentResult failed = paymentResult(order, buyer, false);
        paymentResultHandler.handle(failed);
        paymentResultHandler.handle(failed);   // Kafka delivered the same event twice

        Order after = orderRepository.findById(order.getId()).orElseThrow();
        assertThat(after.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(after.getPaymentStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(stockOf(product)).isEqualTo(5);   // back to 5, not 7
        assertThat(reconciliationService.check(product.getId()).consistent()).isTrue();
    }

    // ------------------------------------------------------------------
    // 4. Payment success confirms the order and the stock stays sold
    // ------------------------------------------------------------------
    @Test
    void paymentSuccess_confirmsOrder() {
        Product product = createProduct(5, 2);
        AuthUser buyer = createUsers(1).get(0);
        Order order = orderService.placeOrder(buyer, request(product, 1), UUID.randomUUID().toString()).order();

        paymentResultHandler.handle(paymentResult(order, buyer, true));

        Order after = orderRepository.findById(order.getId()).orElseThrow();
        assertThat(after.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(after.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);

        ReconcileReport report = reconciliationService.check(product.getId());
        assertThat(report.soldUnits()).isEqualTo(1);
        assertThat(report.reservedUnits()).isZero();
        assertThat(report.consistent()).isTrue();
    }

    // ------------------------------------------------------------------
    // 5. Unpaid order expires, stock returns, and a LATE payment cannot confirm it
    // ------------------------------------------------------------------
    @Test
    void expiredOrder_releasesStock_andLatePaymentIsNotConfirmed() {
        Product product = createProduct(3, 1);
        AuthUser buyer = createUsers(1).get(0);
        Order order = orderService.placeOrder(buyer, request(product, 1), UUID.randomUUID().toString()).order();
        assertThat(stockOf(product)).isEqualTo(2);

        // pretend the payment deadline passed 5 seconds ago
        order.setExpiresAt(Instant.now().minusSeconds(5));
        orderRepository.save(order);

        int expired = expiryService.expireDueOrders();
        assertThat(expired).isGreaterThanOrEqualTo(1);

        Order afterExpiry = orderRepository.findById(order.getId()).orElseThrow();
        assertThat(afterExpiry.getStatus()).isEqualTo(OrderStatus.EXPIRED);
        assertThat(stockOf(product)).isEqualTo(3);

        // the payment service was slow: a SUCCESS arrives after expiry
        paymentResultHandler.handle(paymentResult(order, buyer, true));

        Order afterLatePayment = orderRepository.findById(order.getId()).orElseThrow();
        assertThat(afterLatePayment.getStatus()).isEqualTo(OrderStatus.EXPIRED);   // NOT confirmed
        assertThat(afterLatePayment.getPaymentStatus()).isEqualTo(PaymentStatus.REFUND_REQUIRED);
        assertThat(stockOf(product)).isEqualTo(3);                                  // stock unchanged
    }

    // ------------------------------------------------------------------
    // 6. Purchase limit per user
    // ------------------------------------------------------------------
    @Test
    void purchaseLimit_isEnforced() {
        Product product = createProduct(10, 1);
        AuthUser buyer = createUsers(1).get(0);

        orderService.placeOrder(buyer, request(product, 1), UUID.randomUUID().toString());

        assertThatThrownBy(() -> orderService.placeOrder(buyer, request(product, 1), UUID.randomUUID().toString()))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getCode())
                .isEqualTo("PURCHASE_LIMIT_EXCEEDED");
        assertThat(stockOf(product)).isEqualTo(9);
    }

    // ---------------- helpers ----------------

    private Product createProduct(int stock, int maxPerUser) {
        Instant now = Instant.now();
        return productRepository.save(Product.builder()
                .name("Test Phone " + UUID.randomUUID())
                .description("test")
                .price(new BigDecimal("999.00"))
                .totalStock(stock)
                .availableStock(stock)
                .saleStart(now.minusSeconds(60))
                .saleEnd(now.plusSeconds(3600))
                .maxPerUser(maxPerUser)
                .active(true)
                .build());
    }

    private List<AuthUser> createUsers(int count) {
        List<User> users = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            users.add(User.builder()
                    .username("u-" + UUID.randomUUID())
                    .password("not-used-in-this-test")
                    .role(Role.USER)
                    .build());
        }
        return userRepository.saveAll(users).stream()
                .map(u -> new AuthUser(u.getId(), u.getUsername(), u.getRole()))
                .toList();
    }

    private PlaceOrderRequest request(Product product, int quantity) {
        return new PlaceOrderRequest(product.getId(), quantity);
    }

    private int stockOf(Product product) {
        return productRepository.findById(product.getId()).orElseThrow().getAvailableStock();
    }

    private PaymentResult paymentResult(Order order, AuthUser buyer, boolean success) {
        return PaymentResult.builder()
                .eventId(UUID.randomUUID().toString())
                .orderNumber(order.getOrderNumber())
                .userId(buyer.id())
                .username(buyer.username())
                .paymentId(UUID.randomUUID().toString())
                .success(success)
                .failureReason(success ? null : "Card declined")
                .amount(order.getTotalAmount())
                .processedAt(Instant.now())
                .build();
    }
}
