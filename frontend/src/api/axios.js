import axios from 'axios'

export const api = axios.create({ baseURL: '/api' })

// Payment Service and Notification Service (no login needed)
export const paymentClient = axios.create({ baseURL: '/payment-api' })
export const notificationClient = axios.create({ baseURL: '/notification-api' })

// ---- Request interceptor ----
// Runs before EVERY request made with "api". It adds the JWT token to the header,
// so we do not have to write the token in every API call.
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// ---- Response interceptor ----
// Runs after EVERY response. If the server says 401 (token expired / invalid),
// we clear the saved login and send the user to the login page.
api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status
    const isLoginCall = error.config?.url?.startsWith('/auth/')
    if (status === 401 && !isLoginCall) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  },
)
