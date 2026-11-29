package com.flashsale.order.inventory;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/inventory")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "ADMIN only")
public class InventoryAdminController {

    private final InventoryReconciliationService reconciliationService;

    /** Proof that no overselling happened: total = available + reserved + sold. */
    @GetMapping("/{productId}/reconcile")
    public ReconcileReport reconcile(@PathVariable Long productId) {
        return reconciliationService.check(productId);
    }

    @GetMapping("/reconcile")
    public List<ReconcileReport> reconcileAll() {
        return reconciliationService.checkAll();
    }
}
