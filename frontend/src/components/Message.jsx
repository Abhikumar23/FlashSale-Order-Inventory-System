// A coloured box to show an error or success text.   type = "error" | "success" | "info"
export default function Message({ type = 'info', children }) {
  if (!children) return null
  const colors = {
    error: 'bg-red-50 border-red-200 text-red-700',
    success: 'bg-green-50 border-green-200 text-green-700',
    info: 'bg-blue-50 border-blue-200 text-blue-700',
  }
  return <div className={`border rounded-md px-4 py-3 text-sm ${colors[type]}`}>{children}</div>
}
