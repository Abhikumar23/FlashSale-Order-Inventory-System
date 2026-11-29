import { useEffect, useState } from 'react'
import { getInventoryReport } from '../../api/adminApi.js'
import { getErrorMessage } from '../../utils/helpers.js'
import Spinner from '../../components/Spinner.jsx'
import Message from '../../components/Message.jsx'

// Proof page: for every product,   total stock = available + reserved + sold   must be true.
export default function AdminInventoryPage() {
  const [report, setReport] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  async function loadReport() {
    setLoading(true)
    try {
      const response = await getInventoryReport()
      setReport(response.data)
      setError('')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadReport()
  }, [])

  return (
    <div>
      <div className="flex items-center justify-between mb-2">
        <h1 className="text-2xl font-bold">Inventory Check</h1>
        <button onClick={loadReport} className="px-3 py-1.5 rounded-md border border-gray-300 text-sm hover:bg-gray-100">
          Refresh
        </button>
      </div>
      <p className="text-sm text-gray-500 mb-4">
        Rule: <b>total = available + reserved + sold</b>. If a row says "Mismatch", something is wrong with the stock.
      </p>

      <Message type="error">{error}</Message>

      {loading ? (
        <Spinner />
      ) : (
        <div className="bg-white border border-gray-200 rounded-xl overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-gray-50 text-gray-500 uppercase text-xs">
              <tr>
                <th className="px-4 py-3">Product</th>
                <th className="px-4 py-3">Total</th>
                <th className="px-4 py-3">Available</th>
                <th className="px-4 py-3">Reserved (waiting for payment)</th>
                <th className="px-4 py-3">Sold</th>
                <th className="px-4 py-3">Check</th>
              </tr>
            </thead>
            <tbody>
              {report.map((row) => (
                <tr key={row.productId} className="border-t border-gray-100">
                  <td className="px-4 py-3 font-medium">{row.productName}</td>
                  <td className="px-4 py-3">{row.totalStock}</td>
                  <td className="px-4 py-3">{row.availableStock}</td>
                  <td className="px-4 py-3">{row.reservedUnits}</td>
                  <td className="px-4 py-3">{row.soldUnits}</td>
                  <td className="px-4 py-3">
                    {row.consistent ? (
                      <span className="text-green-700 font-semibold">✔ OK</span>
                    ) : (
                      <span className="text-red-600 font-semibold">✘ Mismatch</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
