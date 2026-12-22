import http from 'k6/http';
import { check } from 'k6';
import { headers, KNOWLEDGE_URL, options as build, question } from './common.js';

export const options = build('mcp', { http_req_duration: ['p(95)<1000'] });

const mcp = { ...headers, Accept: 'application/json, text/event-stream' };
let session;

function post(body, extra) {
  return http.post(`${KNOWLEDGE_URL}/mcp`, JSON.stringify({ jsonrpc: '2.0', ...body }), { headers: { ...mcp, ...extra } });
}

function connect() {
  const res = post({
    id: 0,
    method: 'initialize',
    params: { protocolVersion: '2025-06-18', capabilities: {}, clientInfo: { name: 'k6', version: '1' } },
  });
  session = { 'Mcp-Session-Id': res.headers['Mcp-Session-Id'] };
  post({ method: 'notifications/initialized' }, session);
}

export default function () {
  if (!session) {
    connect();
  }
  const res = post({ id: __ITER + 1, method: 'tools/call', params: { name: 'search_similar_cases', arguments: { query: question() } } }, session);
  check(res, {
    'status 200': (r) => r.status === 200,
    'tool answered': (r) => r.body.includes('"result"') && !r.body.includes('"isError":true'),
  });
}
