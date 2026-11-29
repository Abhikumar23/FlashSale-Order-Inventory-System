package com.flashsale.order.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findByOrderId(Long orderId);

    @Query("select coalesce(sum(r.quantity), 0) from Reservation r " +
           "where r.productId = :productId and r.status = :status")
    long sumQuantity(@Param("productId") Long productId, @Param("status") ReservationStatus status);
}
