import http from 'k6/http'
import { check, sleep } from 'k6'
import { uuidv4 } from 'https://jslib.k6.io/k6-utils/1.4.0/index.js'

export const options = {
  scenarios: {
    transfers: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '10s', target: 50 },
        { duration: '20s', target: 50 },
        { duration: '5s',  target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_failed:   ['rate<0.01'],
    http_req_duration: ['p(95)<500', 'p(99)<1000'],
  },
}

const BASE = 'http://localhost:8080'
const SOURCE = __ENV.SOURCE_ID || '596c2edb-2757-4e1d-a2cd-9ab635094b6a'
const DEST   = __ENV.DEST_ID   || '399652db-6835-43e5-a93c-e2789560ac97'

export function setup() {
  const login = http.post(`${BASE}/auth/login`,
    JSON.stringify({ username: 'alice', password: 'password123' }),
    { headers: { 'Content-Type': 'application/json' } })
  if (login.status !== 200) throw new Error(`login failed: ${login.status}`)
  return { token: login.json('token') }
}

export default function (data) {
  const key = uuidv4()
  const body = JSON.stringify({
    fromAccountId: SOURCE,
    toAccountId: DEST,
    amountMinor: 1,
  })
  const res = http.post(`${BASE}/api/transfers`, body, {
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${data.token}`,
      'Idempotency-Key': key,
    },
  })
  check(res, {
    '201 created': (r) => r.status === 201,
    'completed':  (r) => r.json('status') === 'COMPLETED',
  })
  sleep(0.1)
}