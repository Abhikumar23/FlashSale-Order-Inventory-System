// A small coloured label. We give it a status text and it picks the colour.
const COLORS = {
  // product sale status
  UPCOMING: 'bg-blue-100 text-blue-700',
  ONGOING: 'bg-green-100 text-green-700',
  EXPIRED: 'bg-gray-200 text-gray-600',
  // order status
  PENDING_PAYMENT: 'bg-yellow-100 text-yellow-700',
  CONFIRMED: 'bg-green-100 text-green-700',
  CANCELLED: 'bg-red-100 text-red-700',
  // payment status
  PENDING: 'bg-yellow-100 text-yellow-700',
  PAID: 'bg-green-100 text-green-700',
  SUCCESS: 'bg-green-100 text-green-700',
  FAILED: 'bg-red-100 text-red-700',
  NOT_PAID: 'bg-gray-200 text-gray-600',
  REFUND_REQUIRED: 'bg-orange-100 text-orange-700',
  // notification status
  SENT: 'bg-green-100 text-green-700',
}

export default function StatusBadge({ status }) {
  const color = COLORS[status] || 'bg-gray-100 text-gray-600'
  // "PENDING_PAYMENT" -> "Pending payment"
  const text = status ? status.replaceAll('_', ' ').toLowerCase() : '-'
  return (
    <span className={`inline-block px-2.5 py-0.5 rounded-full text-xs font-semibold capitalize ${color}`}>
      {text}
    </span>
  )
}
