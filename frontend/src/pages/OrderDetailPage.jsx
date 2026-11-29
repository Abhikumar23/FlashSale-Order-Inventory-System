import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getOrder, getOrderHistory } from '../api/orderApi.js'
import { getPaymentByOrder } from '../api/paymentApi.js'
import { getNotificationsByOrder } from '../api/notificationApi.js'
import { formatDate, formatMoney, getErrorMessage } from '../utils/helpers.js'
import StatusBadge from '../components/StatusBadge.jsx'
import Countdown from '../components/Countdown.jsx'
import Spinner from '../components/Spinner.jsx'
import Message from '../components/Message.jsx'

// A short sentence for every order status, so the user understands what is happening.
const STATUS_TEXT = {
  PENDING_PAYMENT: 'Your item is reserved. We are waiting for the payment result...',
  CONFIRMED: 'Payment successful. Your order is confirmed!',
  CANCELLED: 'The payment failed, so the order was cancelled and the item was released.',
  EXPIRED: 'The payment was not completed in time, so the item was released.',
}

export default function OrderDetailPage() {
  const { orderNumber } = useParams()

  const [order, setOrder] = useState(null)
  const [history, setHistory] = useState([])
  const [payment, setPayment] = useState(null)
  const [notifications, setNotifications] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  // Loads everything about this order from 4 different APIs.
  async function loadAll() {
    try {
      // The order + history come from the Order Service. If these fail, the page cannot work.
      const orderResponse = await getOrder(orderNumber)
      const historyResponse = await getOrderHistory(orderNumber)
      setOrder(orderResponse.data)
      setHistory(historyResponse.data)
      setError('')
    } catch (err) {
      setError(getErrorMessage(err))
      setLoading(false)
      return
    }

    // Payment and notifications come from other services and may not exist yet (404).
    // That is normal in the first seconds, so a failure here is simply ignored.
    try {
      const paymentResponse = await getPaymentByOrder(orderNumber)
      setPayment(paymentResponse.data)
    } catch {
      setPayment(null)
    }
    try {
      const notificationResponse = await getNotificationsByOrder(orderNumber)
      setNotifications(notificationResponse.data)
    } catch {
      setNotifications([])
    }
    setLoading(false)
  }

  // 1) load once when the page opens
  useEffect(() => {
    loadAll()
  }, [orderNumber])

  // 2) While the order is still PENDING_PAYMENT, ask the server again every 3 seconds ("polling").
  //    When the status changes to CONFIRMED / CANCELLED / EXPIRED the polling stops.
  const currentStatus = order?.status
  useEffect(() => {
    if (currentStatus === 'PENDING_PAYMENT') {
      const timerId = setInterval(loadAll, 3000)
      return () => clearInterval(timerId)
    }
    // final status reached: load one last time shortly after, to pick up the notification messages
    const timeoutId = setTimeout(loadAll, 2000)
    return () => clearTimeout(timeoutId)
  }, [currentStatus])

  if (loading) return <Spinner />
  if (error && !order) return <Message type="error">{error}</Message>

  return (
    <div className="space-y-5 max-w-3xl">
      <Link to="/my-orders" className="text-sm text-indigo-600 underline">← Back to my orders</Link>

      {/* 1. status box */}
      <div className="bg-white border border-gray-200 rounded-xl p-6">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h1 className="text-xl font-bold">Order {order.orderNumber}</h1>
          <StatusBadge status={order.status} />
        </div>
        <p className="mt-3 text-gray-600">{STATUS_TEXT[order.status]}</p>

        {order.status === 'PENDING_PAYMENT' && (
          <p className="mt-2 text-sm text-yellow-700">
            Reservation ends in <b><Countdown targetTime={order.expiresAt} /></b>
          </p>
        )}
        {order.failureReason && <p className="mt-2 text-sm text-red-600">Reason: {order.failureReason}</p>}
        {order.paymentStatus === 'REFUND_REQUIRED' && (
          <p className="mt-2 text-sm text-orange-600">
            Your payment arrived after the order ended. It will be refunded.
          </p>
        )}
      </div>

      {/* 2. order details */}
      <div className="bg-white border border-gray-200 rounded-xl p-6">
        <h2 className="font-semibold mb-3">Order details</h2>
        <dl className="grid grid-cols-2 gap-y-2 text-sm">
          <dt className="text-gray-500">Product</dt><dd>{order.productName}</dd>
          <dt className="text-gray-500">Quantity</dt><dd>{order.quantity}</dd>
          <dt className="text-gray-500">Price each</dt><dd>{formatMoney(order.unitPrice)}</dd>
          <dt className="text-gray-500">Total</dt><dd className="font-semibold">{formatMoney(order.totalAmount)}</dd>
          <dt className="text-gray-500">Payment status</dt><dd><StatusBadge status={order.paymentStatus} /></dd>
          <dt className="text-gray-500">Placed on</dt><dd>{formatDate(order.createdAt)}</dd>
        </dl>
      </div>

      {/* 3. payment (from Payment Service) */}
      <div className="bg-white border border-gray-200 rounded-xl p-6">
        <h2 className="font-semibold mb-3">Payment</h2>
        {payment ? (
          <dl className="grid grid-cols-2 gap-y-2 text-sm">
            <dt className="text-gray-500">Payment id</dt><dd>{payment.paymentId}</dd>
            <dt className="text-gray-500">Amount</dt><dd>{formatMoney(payment.amount)}</dd>
            <dt className="text-gray-500">Result</dt><dd><StatusBadge status={payment.status} /></dd>
            {payment.failureReason && (
              <>
                <dt className="text-gray-500">Failure reason</dt><dd className="text-red-600">{payment.failureReason}</dd>
              </>
            )}
          </dl>
        ) : (
          <p className="text-sm text-gray-500">Payment is being processed...</p>
        )}
      </div>

      {/* 4. history (from Order Service) */}
      <div className="bg-white border border-gray-200 rounded-xl p-6">
        <h2 className="font-semibold mb-3">Status history</h2>
        <ul className="space-y-3">
          {history.map((item, index) => (
            <li key={index} className="flex gap-3 text-sm">
              <span className="mt-1.5 w-2.5 h-2.5 rounded-full bg-indigo-500 shrink-0" />
              <div>
                <p>
                  <StatusBadge status={item.toStatus} />{' '}
                  <span className="text-gray-400 text-xs">{formatDate(item.createdAt)}</span>
                </p>
                <p className="text-gray-600">{item.reason}</p>
              </div>
            </li>
          ))}
        </ul>
      </div>

      {/* 5. notifications (from Notification Service) */}
      <div className="bg-white border border-gray-200 rounded-xl p-6">
        <h2 className="font-semibold mb-3">Notifications</h2>
        {notifications.length === 0 ? (
          <p className="text-sm text-gray-500">No notifications yet.</p>
        ) : (
          <ul className="space-y-3">
            {notifications.map((n) => (
              <li key={n.id} className="text-sm border border-gray-100 rounded-md p-3">
                <div className="flex items-center justify-between">
                  <span className="font-medium">{n.type.replaceAll('_', ' ')}</span>
                  <StatusBadge status={n.status} />
                </div>
                <p className="text-gray-600 mt-1">{n.message}</p>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  )
}
