import { api } from './axios'


export function getProducts({ status = '', search = '', page = 0, size = 8 } = {}) {
  return api.get('/products', { params: { status, search, page, size } })
}

// GET /api/products/5
export function getProductById(id) {
  return api.get(`/products/${id}`)
}

// ---- ADMIN only (needs an ADMIN token) ----

// POST /api/products
export function createProduct(data) {
  return api.post('/products', data)
}

// PUT /api/products/5
export function updateProduct(id, data) {
  return api.put(`/products/${id}`, data)
}

// DELETE /api/products/5
export function deleteProduct(id) {
  return api.delete(`/products/${id}`)
}
