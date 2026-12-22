import http from 'k6/http';
import { check } from 'k6';
import { headers, KNOWLEDGE_URL, options as build, question } from './common.js';

export const options = build('search', { http_req_duration: ['p(99)<300'] });

export default function () {
  const mode = __ENV.MODE || 'HYBRID';
  const res = http.get(`${KNOWLEDGE_URL}/cases/search?q=${encodeURIComponent(question())}&mode=${mode}`, { headers });
  check(res, { 'status 200': (r) => r.status === 200, 'found cases': (r) => r.json().length > 0 });
}
