import http from 'k6/http';
import { check } from 'k6';
import { headers, options as build, question, TRIAGE_URL } from './common.js';

// With CHAT_PROVIDER=none this measures the pipeline; with a local model it measures the model.
export const options = build('triage', {});

export default function () {
  const res = http.post(`${TRIAGE_URL}/triages`, JSON.stringify({ description: question() }), { headers, timeout: '150s' });
  check(res, { 'status 200 or 201': (r) => r.status === 200 || r.status === 201 });
}
