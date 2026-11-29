import { api } from './axios'


export function placeOrder(productId, quantity, idempotencyKey) {
  return api.post(
    '/orders',
    { productId, quantity },
    { headers: { 'Idempotency-Key': idempotencyKey } },
  )
}

// GET /api/orders?page=0&size=10      (my orders)
export function getMyOrders(page = 0, size = 10) {
  return api.get('/orders', { params: { page, size } })
}

// GET /api/orders/FS-XXXX             (order + payment status)
export function getOrder(orderNumber) {
  return api.get(`/orders/${orderNumber}`)
}

// GET /api/orders/FS-XXXX/history     (every status change)
export function getOrderHistory(orderNumber) {
  return api.get(`/orders/${orderNumber}/history`)
}
