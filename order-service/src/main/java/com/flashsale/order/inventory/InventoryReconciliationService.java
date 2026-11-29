package com.flashsale.order.inventory;

import com.flashsale.order.common.ApiException;
import com.flashsale.order.product.Product;
import com.flashsale.order.product.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryReconciliationService {

    private final ProductRepository productRepository;
    private final ReservationRepository reservationRepository;

    // readOnly transaction = all reads see the same snapshot, so numbers are consistent
    @Transactional(readOnly = true)
    public ReconcileReport check(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("Product not found: " + productId));
        return buildReport(product);
    }

    @Transactional(readOnly = true)
    public List<ReconcileReport> checkAll() {
        return productRepository.findAll().stream().map(this::buildReport).toList();
    }

    private ReconcileReport buildReport(Product product) {
        long reserved = reservationRepository.sumQuantity(product.getId(), ReservationStatus.RESERVED);
        long sold = reservationRepository.sumQuantity(product.getId(), ReservationStatus.CONFIRMED);
        boolean consistent = product.getTotalStock() == product.getAvailableStock() + reserved + sold;
        return new ReconcileReport(product.getId(), product.getName(), product.getTotalStock(),
                product.getAvailableStock(), reserved, sold, consistent);
    }
}
