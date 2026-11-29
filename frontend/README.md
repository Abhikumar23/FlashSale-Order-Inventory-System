# FlashSale Frontend

React (JavaScript) + Vite + Tailwind CSS + Axios. It talks to the three FlashSale backend services.

## Run it

**1. Start the backend** (from the repo root):
```bash
docker compose up -d --build          # or run the services from your IDE
```

**2. Start the frontend:**
```bash
cd frontend
npm install
npm run dev
```
Open **http://localhost:5173**

* Admin login: `admin` / `Admin@123` (created by the backend on first start)
* Customer: click **Register** and create any user

> With `docker compose up --build` the frontend is also started for you on http://localhost:5173 (served by nginx).

## Pages

| URL | Page | Who can open it |
|---|---|---|
| `/` | Shop: product cards, tabs (On sale / Upcoming / Ended / All), search, pagination | everybody |
| `/products/:id` | Product detail, live stock (refreshes every 5 s), **Buy now** | everybody (login needed to buy) |
| `/login`, `/register` | Login and sign-up | everybody |
| `/my-orders` | My orders table | logged-in user |
| `/orders/:orderNumber` | Order status, payment, history, notifications (auto-refresh while payment is pending) | logged-in user |
| `/admin/products` | **Flash Sale table**: add / edit / delete product, status filter, search, pagination | ADMIN |
| `/admin/orders` | All orders with status filter | ADMIN |
| `/admin/inventory` | Stock proof: total = available + reserved + sold | ADMIN |

## Folder structure

```
frontend/
├── index.html
├── vite.config.js          dev server + proxy to the backend
├── package.json
├── Dockerfile, nginx.conf  production image
└── src/
    ├── main.jsx            starts React
    ├── App.jsx             list of pages (routes)
    ├── index.css           turns on Tailwind
    ├── api/                ALL backend calls (Axios) - one file per topic
    │   ├── axios.js        axios instances + token + 401 handling
    │   ├── authApi.js  productApi.js  orderApi.js
    │   └── adminApi.js  paymentApi.js  notificationApi.js
    ├── context/AuthContext.jsx    who is logged in (global)
    ├── components/         small reusable pieces (Navbar, StatusBadge, Pagination, ...)
    ├── pages/              one file per screen
    │   └── admin/          admin screens
    └── utils/helpers.js    date / money / error helper functions
```

## Which page calls which API

| Page | Axios call | Backend endpoint |
|---|---|---|
| Login | `loginUser` | `POST /api/auth/login` |
| Register | `registerUser` | `POST /api/auth/register` |
| Shop, Admin products | `getProducts` | `GET /api/products?status=&search=&page=&size=` |
| Product detail | `getProductById` | `GET /api/products/{id}` |
| Product detail (Buy) | `placeOrder` | `POST /api/orders` + header `Idempotency-Key` |
| Add / Edit / Delete product | `createProduct` / `updateProduct` / `deleteProduct` | `POST` / `PUT` / `DELETE /api/products` |
| My orders | `getMyOrders` | `GET /api/orders` |
| Order detail | `getOrder`, `getOrderHistory` | `GET /api/orders/{no}`, `/history` |
| Order detail | `getPaymentByOrder` | `GET /api/payments/order/{no}` (Payment Service) |
| Order detail | `getNotificationsByOrder` | `GET /api/notifications/order/{no}` (Notification Service) |
| Admin orders | `getAllOrders` | `GET /api/admin/orders` |
| Admin inventory | `getInventoryReport` | `GET /api/admin/inventory/reconcile` |

The concepts behind this code are explained in [`docs/FRONTEND_CONCEPTS.md`](../docs/FRONTEND_CONCEPTS.md).

## Common problems

| Problem | Reason / fix |
|---|---|
| "Cannot reach the server" | Backend is not running. Start it and check `http://localhost:8081/actuator/health` |
| Product list is empty | Backend seeds demo products only on first start (needs `app.seed.enabled=true`). Add one in **Manage Products** |
| Redirected to login again and again | Token expired (2 hours). Login again |
| Admin menu not visible | You are logged in as a normal user. Login as `admin` |
| Payment / notification box empty | They appear a second after the order is placed (Kafka is working in the background) |
