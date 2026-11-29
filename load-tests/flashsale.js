// k6 load test: 1000 customers try to buy 100 phones at the same moment.
//
// Run:   k6 run load-tests/flashsale.js
// Tweak: k6 run -e USERS=500 -e STOCK=50 -e BASE_URL=http://localhost:8081 load-tests/flashsale.js
//
// What it proves:
//   * exactly STOCK orders are created (HTTP 201), everybody else gets 409 OUT_OF_STOCK
//   * retrying with the same Idempotency-Key never creates a second order (HTTP 200 + Idempotent-Replay)
//   * after the test, /api/admin/inventory/{id}/reconcile says total = available + reserved + sold

import http from 'k6/http';
import { check, sleep } from 'k6';
import { Counter } from 'k6/metrics';

const BASE = __ENV.BASE_URL || 'http://localhost:8081';
const USERS = parseInt(__ENV.USERS || '1000');
const STOCK = parseInt(__ENV.STOCK || '100');
const ADMIN_USER = __ENV.ADMIN_USER || 'admin';
const ADMIN_PASS = __ENV.ADMIN_PASS || 'Admin@123';

const created = new Counter('orders_created');
const soldOut = new Counter('orders_sold_out');
const replayed = new Counter('orders_idempotent_replay');
const unexpected = new Counter('unexpected_responses');

export const options = {
  setupTimeout: '10m',   // registering 1000 users (BCrypt) takes a while
  scenarios: {
    flash_sale: {
      executor: 'per-vu-iterations',   // every virtual user = one customer, one attempt
      vus: USERS,
      iterations: 1,
      maxDuration: '3m',
    },
  },
  thresholds: {
    unexpected_responses: ['count==0'],
    orders_created: [`count==${STOCK}`],   // THE guarantee
    http_req_duration: ['p(95)<2000'],
  },
};

const json = { headers: { 'Content-Type': 'application/json' } };

function authHeaders(token, key) {
  const headers = { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` };
  if (key) headers['Idempotency-Key'] = key;
  return { headers };
}

export function setup() {
  // 1. admin logs in and creates a fresh product
  const login = http.post(`${BASE}/api/auth/login`,
    JSON.stringify({ username: ADMIN_USER, password: ADMIN_PASS }), json);
  if (login.status !== 200) throw new Error('Admin login failed: ' + login.body);
  const adminToken = login.json('token');

  const now = Date.now();
  const product = http.post(`${BASE}/api/products`, JSON.stringify({
    name: `Load Test Phone ${now}`,
    description: 'created by k6',
    price: 49999,
    totalStock: STOCK,
    saleStart: new Date(now - 60 * 1000).toISOString(),
    saleEnd: new Date(now + 60 * 60 * 1000).toISOString(),
    maxPerUser: 1,
  }), authHeaders(adminToken));
  if (product.status !== 201) throw new Error('Create product failed: ' + product.body);
  const productId = product.json('id');

  // 2. register all customers (50 at a time)
  const runId = now;
  const tokens = [];
  for (let start = 0; start < USERS; start += 50) {
    const requests = [];
    for (let i = start; i < Math.min(start + 50, USERS); i++) {
      requests.push(['POST', `${BASE}/api/auth/register`,
        JSON.stringify({ username: `k6_${runId}_${i}`, password: 'secret123' }), json]);
    }
    http.batch(requests).forEach((res) => {
      if (res.status !== 201) throw new Error('Register failed: ' + res.body);
      tokens.push(res.json('token'));
    });
  }
  console.log(`Setup done: product ${productId}, ${tokens.length} customers`);
  return { productId, tokens, adminToken };
}

export default function (data) {
  const token = data.tokens[__VU - 1];
  const key = `k6-${__VU}-${Date.now()}`;
  const body = JSON.stringify({ productId: data.productId, quantity: 1 });

  const res = http.post(`${BASE}/api/orders`, body, authHeaders(token, key));

  if (res.status === 201) {
    created.add(1);
    // the client "lost the response" and retries with the SAME key -> must get the SAME order, no new one
    const retry = http.post(`${BASE}/api/orders`, body, authHeaders(token, key));
    const same = check(retry, {
      'retry returns 200': (r) => r.status === 200,
      'retry marked as replay': (r) => r.headers['Idempotent-Replay'] === 'true',
      'retry returns same order': (r) => r.json('orderNumber') === res.json('orderNumber'),
    });
    if (same) replayed.add(1); else unexpected.add(1);
  } else if (res.status === 409 && res.json('code') === 'OUT_OF_STOCK') {
    soldOut.add(1);
  } else {
    unexpected.add(1);
    console.log(`Unexpected: ${res.status} ${res.body}`);
  }
}

export function teardown(data) {
  sleep(20);   // give Kafka + payment service time to finish the payments
  const res = http.get(`${BASE}/api/admin/inventory/${data.productId}/reconcile`, authHeaders(data.adminToken));
  console.log('Inventory report: ' + res.body);
  check(res, {
    'stock is consistent (total = available + reserved + sold)': (r) => r.json('consistent') === true,
    'never oversold (reserved + sold <= stock)': (r) => r.json('reservedUnits') + r.json('soldUnits') <= STOCK,
  });
}
