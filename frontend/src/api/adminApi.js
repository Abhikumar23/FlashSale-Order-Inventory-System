import { api } from './axios'

export function getAllOrders({ status = '', page = 0, size = 10 } = {}) {
  return api.get('/admin/orders', { params: { status, page, size } })
}

// GET /api/admin/inventory/reconcile   (stock check of all products, ADMIN only)
export function getInventoryReport() {
  return api.get('/admin/inventory/reconcile')
}
