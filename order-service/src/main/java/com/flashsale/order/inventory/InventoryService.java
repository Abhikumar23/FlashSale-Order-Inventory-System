package com.flashsale.order.inventory;

import com.flashsale.order.common.ApiException;
import com.flashsale.order.order.Order;
import com.flashsale.order.product.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final ProductRepository productRepository;
    private final ReservationRepository reservationRepository;

    /** Atomic: either all requested units are reserved or an OUT_OF_STOCK error is thrown. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void reserveStock(Long productId, int quantity) {
        int updatedRows = productRepository.reserveStock(productId, quantity);
        if (updatedRows == 0) {
            throw ApiException.conflict("OUT_OF_STOCK", "Sorry, this product is sold out");
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void createReservation(Order order) {
        reservationRepository.save(Reservation.builder()
                .orderId(order.getId())
                .productId(order.getProductId())
                .quantity(order.getQuantity())
                .status(ReservationStatus.RESERVED)
                .expiresAt(order.getExpiresAt())
                .build());
    }

    /** Payment succeeded: RESERVED -> CONFIRMED (stock stays reduced for good). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void confirmReservation(Long orderId) {
        reservationRepository.findByOrderId(orderId).ifPresent(reservation -> {
            if (reservation.getStatus() == ReservationStatus.RESERVED) {
                reservation.setStatus(ReservationStatus.CONFIRMED);
                reservationRepository.save(reservation);
            }
        });
    }

    /**
     * Payment failed or order expired: RESERVED -> RELEASED and the units go back to the product.
     * The status check makes this safe to call twice - stock is given back only once.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void releaseReservation(Long orderId) {
        reservationRepository.findByOrderId(orderId).ifPresent(reservation -> {
            if (reservation.getStatus() == ReservationStatus.RESERVED) {
                reservation.setStatus(ReservationStatus.RELEASED);
                reservationRepository.save(reservation);
                productRepository.releaseStock(reservation.getProductId(), reservation.getQuantity());
            }
        });
    }
}
