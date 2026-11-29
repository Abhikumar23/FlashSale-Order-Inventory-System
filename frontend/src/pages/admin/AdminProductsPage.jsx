import { useEffect, useState } from 'react'
import { getProducts, deleteProduct } from '../../api/productApi.js'
import { formatDate, formatMoney, getErrorMessage } from '../../utils/helpers.js'
import StatusBadge from '../../components/StatusBadge.jsx'
import Pagination from '../../components/Pagination.jsx'
import Spinner from '../../components/Spinner.jsx'
import Message from '../../components/Message.jsx'
import ProductFormModal from '../../components/ProductFormModal.jsx'

const TABS = [
  { label: 'All', value: '' },
  { label: 'Upcoming', value: 'UPCOMING' },
  { label: 'Ongoing', value: 'ONGOING' },
  { label: 'Expired', value: 'EXPIRED' },
]

// Admin "Flash Sale" table: product, dates, stock, status, actions + filter, search, add product, pagination.
export default function AdminProductsPage() {
  const [products, setProducts] = useState([])
  const [status, setStatus] = useState('')
  const [searchText, setSearchText] = useState('')
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  // Pop-up form: showForm decides if it is visible, editingProduct is null for "Add" or a product for "Edit"
  const [showForm, setShowForm] = useState(false)
  const [editingProduct, setEditingProduct] = useState(null)

  async function loadProducts() {
    setLoading(true)
    try {
      const response = await getProducts({ status, search, page, size: 8 })
      setProducts(response.data.content)
      setTotalPages(response.data.totalPages)
      setTotalElements(response.data.totalElements)
      setError('')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  // reload the table whenever the filter, search text or page changes
  useEffect(() => {
    loadProducts()
  }, [status, search, page])

  function openAddForm() {
    setEditingProduct(null)
    setShowForm(true)
  }

  function openEditForm(product) {
    setEditingProduct(product)
    setShowForm(true)
  }

  function handleSaved() {
    setShowForm(false)
    loadProducts() // refresh the table so the new / changed product is visible
  }

  async function handleDelete(product) {
    if (!window.confirm(`Delete "${product.name}"?`)) return
    try {
      await deleteProduct(product.id)
      loadProducts()
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  return (
    <div>
      <div className="flex flex-wrap items-center justify-between gap-3 mb-5">
        <div>
          <h1 className="text-2xl font-bold">Flash Sale</h1>
          <p className="text-sm text-gray-500">{totalElements} products</p>
        </div>
        <button onClick={openAddForm} className="px-4 py-2 rounded-md bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700">
          + Add Product
        </button>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
        <div className="flex gap-2">
          {TABS.map((tab) => (
            <button
              key={tab.label}
              onClick={() => { setStatus(tab.value); setPage(0) }}
              className={`px-3 py-1.5 rounded-md text-sm border ${
                status === tab.value ? 'bg-indigo-600 text-white border-indigo-600' : 'bg-white border-gray-300 text-gray-600 hover:bg-gray-100'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>
        <form
          onSubmit={(e) => { e.preventDefault(); setSearch(searchText); setPage(0) }}
          className="flex gap-2"
        >
          <input
            className="border border-gray-300 rounded-md px-3 py-1.5 text-sm"
            placeholder="Search by name..."
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
          />
          <button className="px-3 py-1.5 rounded-md bg-gray-800 text-white text-sm">Search</button>
        </form>
      </div>

      <Message type="error">{error}</Message>

      {loading ? (
        <Spinner />
      ) : (
        <div className="bg-white border border-gray-200 rounded-xl overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-gray-50 text-gray-500 uppercase text-xs">
              <tr>
                <th className="px-4 py-3">Product</th>
                <th className="px-4 py-3">Start date</th>
                <th className="px-4 py-3">End date</th>
                <th className="px-4 py-3">Stock</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody>
              {products.length === 0 && (
                <tr>
                  <td colSpan={6} className="px-4 py-10 text-center text-gray-500">No products found.</td>
                </tr>
              )}
              {products.map((product) => (
                <tr key={product.id} className="border-t border-gray-100 hover:bg-gray-50">
                  <td className="px-4 py-3">
                    <p className="font-medium">{product.name}</p>
                    <p className="text-xs text-gray-500">{formatMoney(product.price)} · max {product.maxPerUser} per user</p>
                  </td>
                  <td className="px-4 py-3">{formatDate(product.saleStart)}</td>
                  <td className="px-4 py-3">{formatDate(product.saleEnd)}</td>
                  <td className="px-4 py-3">
                    <b>{product.availableStock}</b> / {product.totalStock}
                  </td>
                  <td className="px-4 py-3"><StatusBadge status={product.status} /></td>
                  <td className="px-4 py-3 text-right space-x-2">
                    <button onClick={() => openEditForm(product)} className="text-indigo-600 hover:underline">Edit</button>
                    <button onClick={() => handleDelete(product)} className="text-red-600 hover:underline">Delete</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />

      {showForm && (
        <ProductFormModal
          product={editingProduct}
          onClose={() => setShowForm(false)}
          onSaved={handleSaved}
        />
      )}
    </div>
  )
}
