import http from 'k6/http';
import { check } from 'k6';

const base = __ENV.BASE_URL || 'http://core:8080';
const duration = __ENV.DURATION || '60s';
const readRate = Number(__ENV.READ_RATE || 100);
const orderRate = Number(__ENV.ORDER_RATE || 10);
const reportRate = Number(__ENV.REPORT_RATE || 1);
const firstUser = Number(__ENV.FIRST_USER_ID || 700000000);
const admin = Number(__ENV.ADMIN_ID || 799999999);
const address = Number(__ENV.ADDRESS_ID || 1);
const menu = Number(__ENV.MENU_ID || 1);
const vus = Number(__ENV.PREALLOCATED_VUS || 200);
const maxVus = Number(__ENV.MAX_VUS || 800);

function arrival(rate) {
  return { executor: 'constant-arrival-rate', rate, timeUnit: '1s', duration,
    preAllocatedVUs: vus, maxVUs: maxVus, gracefulStop: '10s' };
}

export const options = {
  scenarios: {
    history: { ...arrival(readRate), exec: 'history' },
    create: { ...arrival(orderRate), exec: 'create' },
    report: { ...arrival(reportRate), exec: 'report' },
  },
  thresholds: {
    'http_req_duration{scenario:history}': ['p(95)<600000'],
    'http_req_duration{scenario:create}': ['p(95)<600000'],
    'http_req_duration{scenario:report}': ['p(95)<600000'],
  },
};

export function history() {
  const id = firstUser + Math.floor(Math.random() * 10000);
  const res = http.get(`${base}/v1/orders?telegram_id=${id}`);
  check(res, { 'history 200': (r) => r.status === 200 });
}

export function create() {
  const id = firstUser + Math.floor(Math.random() * 10000);
  const body = JSON.stringify({ address_id: address, positions: [{ position_id: menu, quantity: 1 }] });
  const res = http.post(`${base}/v1/orders?telegram_id=${id}`, body,
    { headers: { 'Content-Type': 'application/json' } });
  check(res, { 'create 201': (r) => r.status === 201 });
}

export function report() {
  const res = http.get(`${base}/v1/report?telegram_id=${admin}`);
  check(res, { 'report 200': (r) => r.status === 200 });
}
