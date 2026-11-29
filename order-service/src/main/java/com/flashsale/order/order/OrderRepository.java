package com.flashsale.order.order;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    Optional<Order> findByOrderNumberAndUserId(String orderNumber, Long userId);

    Page<Order> findByUserId(Long userId, Pageable pageable);

    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    List<Order> findTop100ByStatusAndExpiresAtBefore(OrderStatus status, Instant time);

    /**
     * SELECT ... FOR UPDATE on one order row. Whoever changes an order's status
     * (payment result consumer, expiry job) takes this lock first, so two of them
     * can never change the same order at the same moment.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.orderNumber = :orderNumber")
    Optional<Order> findByOrderNumberForUpdate(@Param("orderNumber") String orderNumber);

    /** How many units has this user already bought (or is paying for) for this product? */
    @Query("select coalesce(sum(o.quantity), 0) from CustomerOrder o " +
           "where o.userId = :userId and o.productId = :productId and o.status in :statuses")
    long sumQuantityForUser(@Param("userId") Long userId,
                            @Param("productId") Long productId,
                            @Param("statuses") Collection<OrderStatus> statuses);
}
