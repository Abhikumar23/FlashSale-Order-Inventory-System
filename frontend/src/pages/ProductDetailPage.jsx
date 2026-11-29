import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { getProductById } from '../api/productApi.js'
import { placeOrder } from '../api/orderApi.js'
import { useAuth } from '../context/AuthContext.jsx'
import { formatDate, formatMoney, getErrorMessage, makeKey } from '../utils/helpers.js'
import StatusBadge from '../components/StatusBadge.jsx'
import Countdown from '../components/Countdown.jsx'
import Spinner from '../components/Spinner.jsx'
import Message from '../components/Message.jsx'

export default function ProductDetailPage() {
  const { id } = useParams() // the :id from the URL  /products/:id
  const { user } = useAuth()
  const navigate = useNavigate()

  const [product, setProduct] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [quantity, setQuantity] = useState(1)
  const [buying, setBuying] = useState(false)
  const [buyError, setBuyError] = useState('')

  // The Idempotency-Key identifies ONE purchase attempt.
  // If the network breaks and the user clicks Buy again, we send the SAME key,
  // so the server knows it is a retry and does not create a second order.
  const [idempotencyKey, setIdempotencyKey] = useState(() => makeKey())

  // Load the product when the page opens, then refresh it every 5 seconds so the stock number stays live.
  useEffect(() => {
    async function loadProduct() {
      try {
        const response = await getProductById(id)
        setProduct(response.data)
        setError('')
      } catch (err) {
        setError(getErrorMessage(err))
      } finally {
        setLoading(false)
      }
    }

    loadProduct()
    const timerId = setInterval(loadProduct, 5000)
    return () => clearInterval(timerId) // stop refreshing when we leave this page
  }, [id])

  async function handleBuy() {
    if (!user) {
      navigate('/login')
      return
    }

    setBuyError('')
    setBuying(true)
    try {
      const response = await placeOrder(product.id, quantity, idempotencyKey)
      // success -> go to the order page to watch the payment status
      navigate(`/orders/${response.data.orderNumber}`)
    } catch (err) {
      setBuyError(getErrorMessage(err))
      if (err.response) {
        // The server answered with an error (sold out, limit reached, ...). That attempt is finished,
        // so the next click is a NEW attempt and needs a NEW key.
        setIdempotencyKey(makeKey())
      }
      // If there is no err.response, the network failed and we do not know what happened.
      // We KEEP the same key, so clicking Buy again is a safe retry.
    } finally {
      setBuying(false)
    }
  }

  if (loading) return <Spinner />
  if (error && !product) return <Message type="error">{error}</Message>

  const canBuy = product.status === 'ONGOING' && !product.soldOut
  const maxQuantity = Math.min(product.maxPerUser, 10)

  return (
    <div className="grid md:grid-cols-2 gap-8">
      {/* left: product information */}
      <div className="bg-white border border-gray-200 rounded-xl p-6">
        <div className="flex items-center justify-between">
          <h1 className="text-2xl font-bold">{product.name}</h1>
          <StatusBadge status={product.status} />
        </div>
        <p className="text-gray-500 mt-3">{product.description}</p>
        <p className="text-3xl font-bold text-indigo-600 mt-4">{formatMoney(product.price)}</p>

        <div className="mt-5 text-sm text-gray-600 space-y-1">
          <p>Sale starts: {formatDate(product.saleStart)}</p>
          <p>Sale ends: {formatDate(product.saleEnd)}</p>
          <p>Limit: {product.maxPerUser} per customer</p>
        </div>
      </div>

      {/* right: stock + buy box */}
      <div className="bg-white border border-gray-200 rounded-xl p-6 space-y-4">
        <div>
          <p className="text-sm text-gray-500">Stock left</p>
          <p className="text-4xl font-bold">
            {product.availableStock} <span className="text-lg text-gray-400">/ {product.totalStock}</span>
          </p>
          <p className="text-xs text-gray-400">Updates every 5 seconds</p>
        </div>

        {product.status === 'UPCOMING' && (
          <p className="text-blue-700 bg-blue-50 rounded-md px-3 py-2 text-sm">
            Sale starts in <b><Countdown targetTime={product.saleStart} /></b>
          </p>
        )}
        {product.status === 'ONGOING' && (
          <p className="text-green-700 bg-green-50 rounded-md px-3 py-2 text-sm">
            Sale ends in <b><Countdown targetTime={product.saleEnd} /></b>
          </p>
        )}
        {product.status === 'EXPIRED' && <Message type="info">This sale has ended.</Message>}
        {product.soldOut && product.status === 'ONGOING' && <Message type="error">Sold out!</Message>}

        <Message type="error">{buyError}</Message>

        {canBuy && (
          <div className="flex items-center gap-3">
            <label className="text-sm text-gray-600">Quantity</label>
            <select
              className="border border-gray-300 rounded-md px-2 py-1.5"
              value={quantity}
              onChange={(e) => setQuantity(Number(e.target.value))}
            >
              {Array.from({ length: maxQuantity }, (_, index) => index + 1).map((n) => (
                <option key={n} value={n}>{n}</option>
              ))}
            </select>
          </div>
        )}

        <button
          onClick={handleBuy}
          disabled={!canBuy || buying}
          className="w-full bg-indigo-600 text-white py-3 rounded-md font-semibold hover:bg-indigo-700 disabled:bg-gray-300 disabled:cursor-not-allowed"
        >
          {buying ? 'Placing order...' : user ? 'Buy now' : 'Login to buy'}
        </button>

        <p className="text-xs text-gray-400">
          After you buy, we hold the item for you. Pay within 5 minutes or it is released for others.
        </p>
      </div>
    </div>
  )
}
