package com.flashsale.order.order;

import com.flashsale.events.OrderCreated;
import com.flashsale.events.PaymentRequested;
import com.flashsale.events.Topics;
import com.flashsale.order.common.ApiException;
import com.flashsale.order.inventory.InventoryService;
import com.flashsale.order.messaging.OutboxService;
import com.flashsale.order.product.Product;
import com.flashsale.order.product.ProductRepository;
import com.flashsale.order.security.AuthUser;
import com.flashsale.order.security.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final OrderStateService orderStateService;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final InventoryService inventoryService;
    private final OutboxService outboxService;
    private final TransactionTemplate transactionTemplate;

    @Value("${app.order.payment-timeout-seconds:300}")
    private long paymentTimeoutSeconds;

    /**
     * Place an order. This is the heart of the system.
     *
     * Everything inside createOrder() runs in ONE MySQL transaction:
     *   lock user -> idempotency check -> validate sale -> reserve stock (atomic UPDATE)
     *   -> save order + reservation + history + outbox events
     * If anything fails, MySQL rolls everything back, so we never keep stock for a failed order.
     */
    public PlaceOrderResult placeOrder(AuthUser user, PlaceOrderRequest request, String idempotencyKey) {
        // Fast path: a client retry usually ends here without touching stock at all.
        Optional<Order> existing = orderRepository.findByUserIdAndIdempotencyKey(user.id(), idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), request);
        }

        try {
            return transactionTemplate.execute(status -> createOrder(user, request, idempotencyKey));
        } catch (DataIntegrityViolationException e) {
            // Safety net: the UNIQUE(user_id, idempotency_key) constraint rejected a duplicate.
            log.warn("Duplicate idempotency key detected by database for user {}", user.id());
            Order order = orderRepository.findByUserIdAndIdempotencyKey(user.id(), idempotencyKey)
                    .orElseThrow(() -> e);
            return replay(order, request);
        }
    }

    private PlaceOrderResult createOrder(AuthUser authUser, PlaceOrderRequest request, String idempotencyKey) {
        // 1. Lock this user's row. Two requests of the same user now run one after another.
        userRepository.findByIdForUpdate(authUser.id())
                .orElseThrow(() -> ApiException.notFound("User not found"));

        // 2. Check the idempotency key again - the first request may have just finished.
        Optional<Order> existing = orderRepository.findByUserIdAndIdempotencyKey(authUser.id(), idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), request);
        }

        // 3. Validate product and sale window.
        Product product = productRepository.findById(request.productId())
                .filter(Product::isActive)
                .orElseThrow(() -> ApiException.notFound("Product not found: " + request.productId()));

        Instant now = Instant.now();
        if (now.isBefore(product.getSaleStart())) {
            throw ApiException.conflict("SALE_NOT_STARTED", "This sale has not started yet");
        }
        if (now.isAfter(product.getSaleEnd())) {
            throw ApiException.conflict("SALE_ENDED", "This sale has ended");
        }

        // 4. Purchase limit per user.
        long alreadyBought = orderRepository.sumQuantityForUser(authUser.id(), product.getId(),
                List.of(OrderStatus.PENDING_PAYMENT, OrderStatus.CONFIRMED));
        if (alreadyBought + request.quantity() > product.getMaxPerUser()) {
            throw ApiException.conflict("PURCHASE_LIMIT_EXCEEDED",
                    "You can buy at most " + product.getMaxPerUser() + " unit(s) of this product");
        }

        // 5. Reserve stock with one atomic SQL update. Throws OUT_OF_STOCK if not enough is left.
        inventoryService.reserveStock(product.getId(), request.quantity());

        // 6. Save the order, the reservation and the history.
        Order order = Order.builder()
                .orderNumber("FS-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase())
                .userId(authUser.id())
                .username(authUser.username())
                .productId(product.getId())
                .productName(product.getName())
                .quantity(request.quantity())
                .unitPrice(product.getPrice())
                .totalAmount(product.getPrice().multiply(java.math.BigDecimal.valueOf(request.quantity())))
                .status(OrderStatus.PENDING_PAYMENT)
                .paymentStatus(PaymentStatus.PENDING)
                .idempotencyKey(idempotencyKey)
                .expiresAt(now.plusSeconds(paymentTimeoutSeconds))
                .build();
        order = orderRepository.save(order);

        inventoryService.createReservation(order);
        orderStateService.addHistory(order.getId(), null, OrderStatus.PENDING_PAYMENT,
                "Order placed and stock reserved");

        // 7. Outbox: the events are saved in the SAME transaction. A separate publisher sends them to Kafka.
        outboxService.save(Topics.ORDER_CREATED, order.getOrderNumber(), OrderCreated.builder()
                .eventId(UUID.randomUUID().toString())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUserId())
                .username(order.getUsername())
                .productId(order.getProductId())
                .productName(order.getProductName())
                .quantity(order.getQuantity())
                .totalAmount(order.getTotalAmount())
                .createdAt(Instant.now())
                .build());

        outboxService.save(Topics.PAYMENT_REQUESTED, order.getOrderNumber(), PaymentRequested.builder()
                .eventId(UUID.randomUUID().toString())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUserId())
                .username(order.getUsername())
                .amount(order.getTotalAmount())
                .requestedAt(Instant.now())
                .build());

        log.info("Order {} placed by user {} (product {}, qty {})",
                order.getOrderNumber(), order.getUserId(), order.getProductId(), order.getQuantity());
        return new PlaceOrderResult(order, false);
    }

    /** Same idempotency key must always mean the same request. */
    private PlaceOrderResult replay(Order existing, PlaceOrderRequest request) {
        if (!existing.getProductId().equals(request.productId()) || existing.getQuantity() != request.quantity()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "IDEMPOTENCY_KEY_REUSED",
                    "This Idempotency-Key was already used for a different request");
        }
        return new PlaceOrderResult(existing, true);
    }

    // ---------------- read APIs ----------------

    public Page<OrderResponse> myOrders(Long userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable).map(OrderResponse::from);
    }

    public OrderResponse getMyOrder(Long userId, String orderNumber) {
        return OrderResponse.from(findOwned(userId, orderNumber));
    }

    public List<OrderStatusHistoryResponse> getHistory(Long userId, String orderNumber) {
        Order order = findOwned(userId, orderNumber);
        return historyRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
                .map(OrderStatusHistoryResponse::from)
                .toList();
    }

    public Page<OrderResponse> adminList(OrderStatus status, Pageable pageable) {
        Page<Order> page = (status == null) ? orderRepository.findAll(pageable)
                : orderRepository.findByStatus(status, pageable);
        return page.map(OrderResponse::from);
    }

    private Order findOwned(Long userId, String orderNumber) {
        return orderRepository.findByOrderNumberAndUserId(orderNumber, userId)
                .orElseThrow(() -> ApiException.notFound("Order not found: " + orderNumber));
    }
}
