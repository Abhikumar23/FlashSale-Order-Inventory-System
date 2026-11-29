import { Routes, Route, Link } from 'react-router-dom'
import Navbar from './components/Navbar.jsx'
import ProtectedRoute from './components/ProtectedRoute.jsx'

import ShopPage from './pages/ShopPage.jsx'
import ProductDetailPage from './pages/ProductDetailPage.jsx'
import LoginPage from './pages/LoginPage.jsx'
import RegisterPage from './pages/RegisterPage.jsx'
import MyOrdersPage from './pages/MyOrdersPage.jsx'
import OrderDetailPage from './pages/OrderDetailPage.jsx'
import AdminProductsPage from './pages/admin/AdminProductsPage.jsx'
import AdminOrdersPage from './pages/admin/AdminOrdersPage.jsx'
import AdminInventoryPage from './pages/admin/AdminInventoryPage.jsx'

export default function App() {
  return (
    <>
      <Navbar />
      <main className="max-w-6xl mx-auto px-4 py-6">
        <Routes>
          {/* public pages */}
          <Route path="/" element={<ShopPage />} />
          <Route path="/products/:id" element={<ProductDetailPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />

          {/* pages for logged-in users */}
          <Route path="/my-orders" element={<ProtectedRoute><MyOrdersPage /></ProtectedRoute>} />
          <Route path="/orders/:orderNumber" element={<ProtectedRoute><OrderDetailPage /></ProtectedRoute>} />

          {/* pages only for ADMIN */}
          <Route path="/admin/products" element={<ProtectedRoute adminOnly><AdminProductsPage /></ProtectedRoute>} />
          <Route path="/admin/orders" element={<ProtectedRoute adminOnly><AdminOrdersPage /></ProtectedRoute>} />
          <Route path="/admin/inventory" element={<ProtectedRoute adminOnly><AdminInventoryPage /></ProtectedRoute>} />

          {/* anything else */}
          <Route
            path="*"
            element={
              <div className="text-center py-20">
                <p className="text-5xl font-bold text-gray-300">404</p>
                <p className="mt-2 text-gray-500">Page not found</p>
                <Link to="/" className="text-indigo-600 underline mt-4 inline-block">Go to shop</Link>
              </div>
            }
          />
        </Routes>
      </main>
    </>
  )
}
