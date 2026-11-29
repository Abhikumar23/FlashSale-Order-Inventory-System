import { useEffect, useState } from 'react'
import { getProducts } from '../api/productApi.js'
import { getErrorMessage } from '../utils/helpers.js'
import ProductCard from '../components/ProductCard.jsx'
import Pagination from '../components/Pagination.jsx'
import Spinner from '../components/Spinner.jsx'
import Message from '../components/Message.jsx'

const TABS = [
  { label: 'On sale now', value: 'ONGOING' },
  { label: 'Upcoming', value: 'UPCOMING' },
  { label: 'Ended', value: 'EXPIRED' },
  { label: 'All', value: '' },
]

export default function ShopPage() {

  const [products, setProducts] = useState([])
  const [status, setStatus] = useState('ONGOING')
  const [searchText, setSearchText] = useState('') // what the user is typing
  const [search, setSearch] = useState('')         // what we actually search (after pressing the button)
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  // ---- useEffect: runs the code when the page opens, and again whenever status / search / page changes ----
  useEffect(() => {
    async function loadProducts() {
      setLoading(true)
      setError('')
      try {
        const response = await getProducts({ status, search, page, size: 8 })
        setProducts(response.data.content)         // the list of products
        setTotalPages(response.data.totalPages)    // how many pages exist
      } catch (err) {
        setError(getErrorMessage(err))
      } finally {
        setLoading(false)
      }
    }
    loadProducts()
  }, [status, search, page])

  function changeTab(value) {
    setStatus(value)
    setPage(0) // a new filter always starts from the first page
  }

  function handleSearch(event) {
    event.preventDefault()
    setSearch(searchText)
    setPage(0)
  }

  return (
    <div>
      <h1 className="text-2xl font-bold mb-1">Flash Sale</h1>
      <p className="text-gray-500 mb-5">Limited stock. Be quick!</p>

      <div className="flex flex-wrap items-center justify-between gap-3 mb-6">
        <div className="flex gap-2">
          {TABS.map((tab) => (
            <button
              key={tab.label}
              onClick={() => changeTab(tab.value)}
              className={`px-3 py-1.5 rounded-full text-sm border ${
                status === tab.value
                  ? 'bg-indigo-600 text-white border-indigo-600'
                  : 'bg-white text-gray-600 border-gray-300 hover:bg-gray-100'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        <form onSubmit={handleSearch} className="flex gap-2">
          <input
            className="border border-gray-300 rounded-md px-3 py-1.5 text-sm"
            placeholder="Search product..."
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
          />
          <button className="px-3 py-1.5 rounded-md bg-gray-800 text-white text-sm">Search</button>
        </form>
      </div>

      <Message type="error">{error}</Message>

      {loading ? (
        <Spinner />
      ) : products.length === 0 ? (
        <p className="text-center text-gray-500 py-10">No products found.</p>
      ) : (
        <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-5">
          {products.map((product) => (
            <ProductCard key={product.id} product={product} />
          ))}
        </div>
      )}

      <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
    </div>
  )
}
