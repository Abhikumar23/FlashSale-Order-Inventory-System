// Small helper functions used in many pages.

// 59999 -> ₹59,999.00
export function formatMoney(amount) {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(amount)
}

// "2026-11-01T10:00:00Z" -> "1 Nov 2026, 3:30 pm" (in the user's local time zone)
export function formatDate(isoString) {
  if (!isoString) return '-'
  return new Date(isoString).toLocaleString('en-IN', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  })
}

export function toInputValue(isoString) {
  if (!isoString) return ''
  const date = new Date(isoString)
  const pad = (n) => String(n).padStart(2, '0')
  return (
    `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
    `T${pad(date.getHours())}:${pad(date.getMinutes())}`
  )
}

// value of <input type="datetime-local"> -> ISO string for the backend
export function toIsoString(inputValue) {
  return new Date(inputValue).toISOString()
}

// Makes a readable error text from an axios error.
// Our backend errors look like: { code: "OUT_OF_STOCK", message: "Sorry, this product is sold out" }
export function getErrorMessage(error) {
  if (error.response?.data?.message) {
    return error.response.data.message
  }
  if (error.request && !error.response) {
    return 'Cannot reach the server. Is the backend running?'
  }
  return 'Something went wrong. Please try again.'
}

// Makes a unique id for one purchase attempt (used as the Idempotency-Key).
// crypto.randomUUID only works on https or localhost, so we have a simple backup.
export function makeKey() {
  if (window.crypto && window.crypto.randomUUID) {
    return window.crypto.randomUUID()
  }
  return Date.now() + '-' + Math.random().toString(36).slice(2)
}
