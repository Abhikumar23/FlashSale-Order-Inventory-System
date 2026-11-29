package com.flashsale.order.order;

import com.flashsale.order.cache.RateLimiter;
import com.flashsale.order.common.ApiException;
import com.flashsale.order.security.AuthUser;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Place orders and check order / payment status")
public class OrderController {

    private final OrderService orderService;
    private final RateLimiter rateLimiter;

    @Value("${app.rate-limit.max-requests:5}")
    private int maxRequests;

    @Value("${app.rate-limit.window-seconds:10}")
    private int windowSeconds;

    /**
     * Buy a product.
     * The Idempotency-Key header must be unique per purchase attempt (a UUID from the client).
     * If the client retries with the SAME key, it gets the SAME order back (HTTP 200, header Idempotent-Replay: true).
     */
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(description = "Unique key for this purchase attempt, e.g. a UUID")
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody PlaceOrderRequest request) {

        if (idempotencyKey.isBlank() || idempotencyKey.length() > 100) {
            throw ApiException.badRequest("INVALID_IDEMPOTENCY_KEY", "Idempotency-Key must be 1 to 100 characters");
        }
        if (!rateLimiter.isAllowed("purchase:" + user.id(), maxRequests, windowSeconds)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                    "Too many purchase requests. Please wait a few seconds.");
        }

        PlaceOrderResult result = orderService.placeOrder(user, request, idempotencyKey);
        OrderResponse body = OrderResponse.from(result.order());

        if (result.replayed()) {
            return ResponseEntity.ok().header("Idempotent-Replay", "true").body(body);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @GetMapping
    public Page<OrderResponse> myOrders(@AuthenticationPrincipal AuthUser user,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "10") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return orderService.myOrders(user.id(),
                PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "id")));
    }

    /** Order + payment status of one order. */
    @GetMapping("/{orderNumber}")
    public OrderResponse getOrder(@AuthenticationPrincipal AuthUser user, @PathVariable String orderNumber) {
        return orderService.getMyOrder(user.id(), orderNumber);
    }

    /** Every status change of the order, oldest first. */
    @GetMapping("/{orderNumber}/history")
    public List<OrderStatusHistoryResponse> getHistory(@AuthenticationPrincipal AuthUser user,
                                                       @PathVariable String orderNumber) {
        return orderService.getHistory(user.id(), orderNumber);
    }
}
