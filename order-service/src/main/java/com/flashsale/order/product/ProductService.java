package com.flashsale.order.product;

import com.flashsale.order.cache.ProductCache;
import com.flashsale.order.common.ApiException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductCache productCache;
    private final EntityManager entityManager;

    @Transactional
    public ProductResponse create(ProductRequest request) {
        validateDates(request);
        Product product = Product.builder()
                .name(request.name().trim())
                .description(request.description())
                .price(request.price())
                .totalStock(request.totalStock())
                .availableStock(request.totalStock())
                .saleStart(request.saleStart())
                .saleEnd(request.saleEnd())
                .maxPerUser(request.maxPerUser())
                .active(true)
                .build();
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        validateDates(request);
        Product product = findActive(id);

        // If admin changes totalStock, change availableStock by the same difference (atomic SQL).
        int diff = request.totalStock() - product.getTotalStock();
        if (diff != 0 && productRepository.adjustStock(id, diff) == 0) {
            throw ApiException.conflict("STOCK_TOO_LOW",
                    "Cannot reduce total stock below the units that are already reserved or sold");
        }

        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setTotalStock(request.totalStock());
        product.setSaleStart(request.saleStart());
        product.setSaleEnd(request.saleEnd());
        product.setMaxPerUser(request.maxPerUser());
        productRepository.saveAndFlush(product);

        // The atomic stock update bypassed the entity, so reload it to show the real availableStock.
        entityManager.refresh(product);

        productCache.evict(id);
        return ProductResponse.from(product);
    }

    /** Soft delete: the row stays (old orders still point to it), but it is hidden from the sale. */
    @Transactional
    public void delete(Long id) {
        Product product = findActive(id);
        product.setActive(false);
        productRepository.save(product);
        productCache.evict(id);
    }

    public ProductResponse getById(Long id) {
        Optional<ProductResponse> cached = productCache.get(id);
        if (cached.isPresent()) {
            return cached.get().refreshStatus();
        }
        ProductResponse response = ProductResponse.from(findActive(id));
        productCache.put(response);
        return response;
    }

    /** status can be UPCOMING, ONGOING, EXPIRED or null/blank for all. */
    public Page<ProductResponse> list(String status, String search, Pageable pageable) {
        String name = search == null ? "" : search.trim();
        Instant now = Instant.now();

        Page<Product> page;
        if (status == null || status.isBlank() || status.equalsIgnoreCase("ALL")) {
            page = productRepository.findByActiveTrueAndNameContainingIgnoreCase(name, pageable);
        } else {
            SaleStatus saleStatus;
            try {
                saleStatus = SaleStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw ApiException.badRequest("INVALID_STATUS", "status must be UPCOMING, ONGOING or EXPIRED");
            }
            page = switch (saleStatus) {
                case UPCOMING -> productRepository
                        .findByActiveTrueAndNameContainingIgnoreCaseAndSaleStartAfter(name, now, pageable);
                case ONGOING -> productRepository
                        .findByActiveTrueAndNameContainingIgnoreCaseAndSaleStartBeforeAndSaleEndAfter(name, now, now, pageable);
                case EXPIRED -> productRepository
                        .findByActiveTrueAndNameContainingIgnoreCaseAndSaleEndBefore(name, now, pageable);
            };
        }
        return page.map(ProductResponse::from);
    }

    private Product findActive(Long id) {
        return productRepository.findById(id)
                .filter(Product::isActive)
                .orElseThrow(() -> ApiException.notFound("Product not found: " + id));
    }

    private void validateDates(ProductRequest request) {
        if (!request.saleEnd().isAfter(request.saleStart())) {
            throw ApiException.badRequest("INVALID_SALE_WINDOW", "saleEnd must be after saleStart");
        }
    }
}
