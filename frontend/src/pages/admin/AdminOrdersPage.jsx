import { useEffect, useState } from 'react'
import { getAllOrders } from '../../api/adminApi.js'
import { formatDate, formatMoney, getErrorMessage } from '../../utils/helpers.js'
import StatusBadge from '../../components/StatusBadge.jsx'
import Pagination from '../../components/Pagination.jsx'
import Spinner from '../../components/Spinner.jsx'
import Message from '../../components/Message.jsx'

const STATUS_OPTIONS = ['', 'PENDING_PAYMENT', 'CONFIRMED', 'CANCELLED', 'EXPIRED']

export default function AdminOrdersPage() {
  const [orders, setOrders] = useState([])
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    async function loadOrders() {
      setLoading(true)
      try {
        const response = await getAllOrders({ status, page, size: 10 })
        setOrders(response.data.content)
        setTotalPages(response.data.totalPages)
        setError('')
      } catch (err) {
        setError(getErrorMessage(err))
      } finally {
        setLoading(false)
      }
    }
    loadOrders()
  }, [status, page])

  return (
    <div>
      <div className="flex items-center justify-between mb-4">
        <h1 className="text-2xl font-bold">All Orders</h1>
        <select
          className="border border-gray-300 rounded-md px-3 py-1.5 text-sm"
          value={status}
          onChange={(e) => { setStatus(e.target.value); setPage(0) }}
        >
          {STATUS_OPTIONS.map((option) => (
            <option key={option} value={option}>
              {option === '' ? 'All statuses' : option.replaceAll('_', ' ')}
            </option>
          ))}
        </select>
      </div>

      <Message type="error">{error}</Message>

      {loading ? (
        <Spinner />
      ) : (
        <div className="bg-white border border-gray-200 rounded-xl overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-gray-50 text-gray-500 uppercase text-xs">
              <tr>
                <th className="px-4 py-3">Order</th>
                <th className="px-4 py-3">Product</th>
                <th className="px-4 py-3">Qty</th>
                <th className="px-4 py-3">Amount</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Payment</th>
                <th className="px-4 py-3">Placed on</th>
              </tr>
            </thead>
            <tbody>
              {orders.length === 0 && (
                <tr><td colSpan={7} className="px-4 py-10 text-center text-gray-500">No orders found.</td></tr>
              )}
              {orders.map((order) => (
                <tr key={order.orderNumber} className="border-t border-gray-100 hover:bg-gray-50">
                  <td className="px-4 py-3 font-medium">{order.orderNumber}</td>
                  <td className="px-4 py-3">{order.productName}</td>
                  <td className="px-4 py-3">{order.quantity}</td>
                  <td className="px-4 py-3">{formatMoney(order.totalAmount)}</td>
                  <td className="px-4 py-3"><StatusBadge status={order.status} /></td>
                  <td className="px-4 py-3"><StatusBadge status={order.paymentStatus} /></td>
                  <td className="px-4 py-3">{formatDate(order.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
    </div>
  )
}
