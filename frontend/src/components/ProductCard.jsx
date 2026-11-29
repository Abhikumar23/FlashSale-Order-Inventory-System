import { Link } from 'react-router-dom'
import StatusBadge from './StatusBadge.jsx'
import { formatMoney, formatDate } from '../utils/helpers.js'

export default function ProductCard({ product }) {
  // how much of the stock is already taken (for the progress bar)
  const soldPercent = Math.round(((product.totalStock - product.availableStock) / product.totalStock) * 100)

  return (
    <div className="bg-white rounded-xl border border-gray-200 p-5 flex flex-col shadow-sm hover:shadow-md transition">
      <div className="flex items-start justify-between gap-2">
        <h3 className="font-semibold text-lg leading-tight">{product.name}</h3>
        <StatusBadge status={product.status} />
      </div>

      <p className="text-sm text-gray-500 mt-2 line-clamp-2 min-h-10">{product.description}</p>

      <p className="text-2xl font-bold text-indigo-600 mt-3">{formatMoney(product.price)}</p>

      {/* progress bar */}
      <div className="mt-3">
        <div className="h-2 bg-gray-200 rounded-full overflow-hidden">
          <div className="h-2 bg-indigo-500" style={{ width: `${soldPercent}%` }} />
        </div>
        <p className="text-xs text-gray-500 mt-1">
          {product.soldOut ? 'Sold out' : `${product.availableStock} of ${product.totalStock} left`}
        </p>
      </div>

      <p className="text-xs text-gray-400 mt-3">
        {formatDate(product.saleStart)} → {formatDate(product.saleEnd)}
      </p>

      <Link
        to={`/products/${product.id}`}
        className="mt-4 text-center bg-indigo-600 text-white py-2 rounded-md text-sm font-medium hover:bg-indigo-700"
      >
        View details
      </Link>
    </div>
  )
}
