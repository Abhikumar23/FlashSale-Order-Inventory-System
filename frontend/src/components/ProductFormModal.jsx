import { useState } from 'react'
import { createProduct, updateProduct } from '../api/productApi.js'
import { getErrorMessage, toInputValue, toIsoString } from '../utils/helpers.js'
import Message from './Message.jsx'

// A pop-up form used for BOTH "Add product" and "Edit product".
//   product = null      -> add mode (empty form)
//   product = {...}     -> edit mode (form filled with the product)
//   onClose()           -> called when the user closes the pop-up
//   onSaved()           -> called after a successful save (the parent reloads the table)
export default function ProductFormModal({ product, onClose, onSaved }) {
  const isEdit = product !== null

  // One state variable per input. Inputs always give us text, so we keep them as text.
  const [name, setName] = useState(product?.name ?? '')
  const [description, setDescription] = useState(product?.description ?? '')
  const [price, setPrice] = useState(product?.price ?? '')
  const [totalStock, setTotalStock] = useState(product?.totalStock ?? '')
  const [maxPerUser, setMaxPerUser] = useState(product?.maxPerUser ?? 1)
  const [saleStart, setSaleStart] = useState(toInputValue(product?.saleStart))
  const [saleEnd, setSaleEnd] = useState(toInputValue(product?.saleEnd))

  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault() // stop the browser from reloading the page
    setError('')

    if (new Date(saleEnd) <= new Date(saleStart)) {
      setError('Sale end must be after sale start')
      return
    }

    // Build the body exactly like the backend expects it (numbers as numbers, dates as ISO text)
    const data = {
      name,
      description,
      price: Number(price),
      totalStock: Number(totalStock),
      maxPerUser: Number(maxPerUser),
      saleStart: toIsoString(saleStart),
      saleEnd: toIsoString(saleEnd),
    }

    setSaving(true)
    try {
      if (isEdit) {
        await updateProduct(product.id, data)
      } else {
        await createProduct(data)
      }
      onSaved()
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const inputClass = 'w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-300'
  const labelClass = 'block text-sm font-medium text-gray-700 mb-1'

  return (
    <div className="fixed inset-0 bg-black/40 flex items-center justify-center p-4 z-50">
      <form onSubmit={handleSubmit} className="bg-white rounded-xl w-full max-w-lg p-6 space-y-4 max-h-[90vh] overflow-y-auto">
        <h2 className="text-xl font-bold">{isEdit ? 'Edit product' : 'Add product'}</h2>

        <Message type="error">{error}</Message>

        <div>
          <label className={labelClass}>Product name</label>
          <input className={inputClass} value={name} onChange={(e) => setName(e.target.value)} required />
        </div>

        <div>
          <label className={labelClass}>Description</label>
          <textarea className={inputClass} rows={2} value={description} onChange={(e) => setDescription(e.target.value)} />
        </div>

        <div className="grid grid-cols-3 gap-3">
          <div>
            <label className={labelClass}>Price (₹)</label>
            <input className={inputClass} type="number" min="0.01" step="0.01" value={price} onChange={(e) => setPrice(e.target.value)} required />
          </div>
          <div>
            <label className={labelClass}>Total stock</label>
            <input className={inputClass} type="number" min="1" value={totalStock} onChange={(e) => setTotalStock(e.target.value)} required />
          </div>
          <div>
            <label className={labelClass}>Max per user</label>
            <input className={inputClass} type="number" min="1" value={maxPerUser} onChange={(e) => setMaxPerUser(e.target.value)} required />
          </div>
        </div>

        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className={labelClass}>Sale start</label>
            <input className={inputClass} type="datetime-local" value={saleStart} onChange={(e) => setSaleStart(e.target.value)} required />
          </div>
          <div>
            <label className={labelClass}>Sale end</label>
            <input className={inputClass} type="datetime-local" value={saleEnd} onChange={(e) => setSaleEnd(e.target.value)} required />
          </div>
        </div>

        <div className="flex justify-end gap-3 pt-2">
          <button type="button" onClick={onClose} className="px-4 py-2 rounded-md border border-gray-300 text-sm hover:bg-gray-100">
            Cancel
          </button>
          <button type="submit" disabled={saving} className="px-4 py-2 rounded-md bg-indigo-600 text-white text-sm hover:bg-indigo-700 disabled:opacity-50">
            {saving ? 'Saving...' : 'Save product'}
          </button>
        </div>
      </form>
    </div>
  )
}
