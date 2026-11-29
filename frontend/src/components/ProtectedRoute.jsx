import { Navigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

// Wrap a page with this component to protect it.
//   <ProtectedRoute> ... </ProtectedRoute>                 -> only logged-in users
//   <ProtectedRoute adminOnly> ... </ProtectedRoute>       -> only ADMIN users
export default function ProtectedRoute({ children, adminOnly = false }) {
  const { user, isAdmin } = useAuth()

  if (!user) {
    return <Navigate to="/login" replace />
  }
  if (adminOnly && !isAdmin) {
    return <Navigate to="/" replace />
  }
  return children
}
