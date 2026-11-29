import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

export default function Navbar() {
  const { user, isAdmin, logout } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/login')
  }

  // NavLink gives us "isActive" so we can highlight the current page
  const linkClass = ({ isActive }) =>
    `px-3 py-2 rounded-md text-sm font-medium ${
      isActive ? 'bg-indigo-100 text-indigo-700' : 'text-gray-600 hover:bg-gray-100'
    }`

  return (
    <nav className="bg-white border-b border-gray-200">
      <div className="max-w-6xl mx-auto px-4 h-14 flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Link to="/" className="text-xl font-bold text-indigo-600 mr-4">
            ⚡ FlashSale
          </Link>
          <NavLink to="/" end className={linkClass}>
            Shop
          </NavLink>
          {user && (
            <NavLink to="/my-orders" className={linkClass}>
              My Orders
            </NavLink>
          )}
          {isAdmin && (
            <>
              <NavLink to="/admin/products" className={linkClass}>
                Manage Products
              </NavLink>
              <NavLink to="/admin/orders" className={linkClass}>
                All Orders
              </NavLink>
              <NavLink to="/admin/inventory" className={linkClass}>
                Inventory Check
              </NavLink>
            </>
          )}
        </div>

        <div className="flex items-center gap-3 text-sm">
          {user ? (
            <>
              <span className="text-gray-600">
                Hi, <b>{user.username}</b> {isAdmin && <span className="text-xs text-indigo-600">(admin)</span>}
              </span>
              <button
                onClick={handleLogout}
                className="px-3 py-1.5 rounded-md border border-gray-300 hover:bg-gray-100"
              >
                Logout
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="px-3 py-1.5 rounded-md border border-gray-300 hover:bg-gray-100">
                Login
              </Link>
              <Link to="/register" className="px-3 py-1.5 rounded-md bg-indigo-600 text-white hover:bg-indigo-700">
                Register
              </Link>
            </>
          )}
        </div>
      </div>
    </nav>
  )
}
