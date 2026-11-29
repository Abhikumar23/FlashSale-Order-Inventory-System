package com.flashsale.order.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface ProductRepository extends JpaRepository<Product, Long> {


    @Modifying
    @Query("update Product p set p.availableStock = p.availableStock - :qty " +
           "where p.id = :id and p.active = true and p.availableStock >= :qty")
    int reserveStock(@Param("id") Long id, @Param("qty") int qty);

    /** Gives stock back (payment failed / order expired). */
    @Modifying
    @Query("update Product p set p.availableStock = p.availableStock + :qty where p.id = :id")
    int releaseStock(@Param("id") Long id, @Param("qty") int qty);

    /** Used when an admin changes totalStock. diff can be negative, but stock never goes below 0. */
    @Modifying
    @Query("update Product p set p.availableStock = p.availableStock + :diff " +
           "where p.id = :id and p.availableStock + :diff >= 0")
    int adjustStock(@Param("id") Long id, @Param("diff") int diff);

    Page<Product> findByActiveTrueAndNameContainingIgnoreCase(String name, Pageable pageable);

    Page<Product> findByActiveTrueAndNameContainingIgnoreCaseAndSaleStartAfter(
            String name, Instant now, Pageable pageable);

    Page<Product> findByActiveTrueAndNameContainingIgnoreCaseAndSaleStartBeforeAndSaleEndAfter(
            String name, Instant startBefore, Instant endAfter, Pageable pageable);

    Page<Product> findByActiveTrueAndNameContainingIgnoreCaseAndSaleEndBefore(
            String name, Instant now, Pageable pageable);
}
