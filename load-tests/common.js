import { SharedArray } from 'k6/data';

export const KNOWLEDGE_URL = __ENV.KNOWLEDGE_URL || 'http://localhost:8080';
export const TRIAGE_URL = __ENV.TRIAGE_URL || 'http://localhost:8082';
export const headers = { 'Content-Type': 'application/json', 'X-API-Key': __ENV.CASEBASE_API_KEY };

const questions = new SharedArray('questions', () =>
  open('../eval/datasets/search-v1.jsonl').trim().split('\n').map((line) => JSON.parse(line).question));

export const question = () => questions[Math.floor(Math.random() * questions.length)];

export const options = (scenario, thresholds) => ({
  scenarios: {
    [scenario]: {
      executor: 'constant-vus',
      vus: Number(__ENV.VUS || 5),
      duration: __ENV.DURATION || '45s',
    },
  },
  summaryTrendStats: ['avg', 'p(50)', 'p(95)', 'p(99)', 'max'],
  thresholds: { http_req_failed: ['rate<0.01'], ...thresholds },
});
