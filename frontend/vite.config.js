import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

// The "proxy" forwards API calls from the browser to the backend services.
// Browser calls  /api/products  ->  http://localhost:8081/api/products
// Because the browser only talks to Vite (same origin), we never get CORS errors.
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8081', // Order Service
      '/payment-api': {
        target: 'http://localhost:8082', // Payment Service
        rewrite: (path) => path.replace(/^\/payment-api/, '/api'),
      },
      '/notification-api': {
        target: 'http://localhost:8083', // Notification Service
        rewrite: (path) => path.replace(/^\/notification-api/, '/api'),
      },
    },
  },
})
