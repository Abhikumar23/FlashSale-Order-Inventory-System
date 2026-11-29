// page is ZERO based (the backend starts counting pages from 0), so we show page + 1 to the user.
export default function Pagination({ page, totalPages, onPageChange }) {
  if (totalPages <= 1) return null

  const buttonClass = 'px-3 py-1.5 rounded-md border border-gray-300 text-sm disabled:opacity-40 hover:bg-gray-100'

  return (
    <div className="flex items-center justify-center gap-3 mt-6">
      <button className={buttonClass} disabled={page === 0} onClick={() => onPageChange(page - 1)}>
        ← Previous
      </button>
      <span className="text-sm text-gray-600">
        Page {page + 1} of {totalPages}
      </span>
      <button className={buttonClass} disabled={page + 1 >= totalPages} onClick={() => onPageChange(page + 1)}>
        Next →
      </button>
    </div>
  )
}
