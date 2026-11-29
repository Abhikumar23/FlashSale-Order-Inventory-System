import { createContext, useContext, useState } from 'react'

// Context = a "global box" any component can read from, so we do not pass the user down through every component.
const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  // When the page is refreshed, read the saved user from localStorage so the user stays logged in.
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('user')
    return saved ? JSON.parse(saved) : null
  })

  // data = response of /auth/login or /auth/register: { token, userId, username, role }
  function login(data) {
    localStorage.setItem('token', data.token)
    const userInfo = { userId: data.userId, username: data.username, role: data.role }
    localStorage.setItem('user', JSON.stringify(userInfo))
    setUser(userInfo)
  }

  function logout() {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    setUser(null)
  }

  const isAdmin = user?.role === 'ADMIN'

  return (
    <AuthContext.Provider value={{ user, isAdmin, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

// Small helper so components can write:  const { user, logout } = useAuth()
export function useAuth() {
  return useContext(AuthContext)
}
