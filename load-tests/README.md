# Load tests

```bash
export CASEBASE_API_KEY=change-me
load-tests/run.sh search                 # -e MODE=FULL_TEXT|VECTOR|HYBRID  -e VUS=5  -e DURATION=45s
load-tests/run.sh mcp
load-tests/run.sh triage                 # start triage-service with CHAT_PROVIDER=none to leave the model out
```

On Docker Desktop, host networking must be enabled. In CI: Actions > Load test > Run workflow.

## Results

2026-12-22, [run 51046574065](https://github.com/hugaojanuario/casebase/actions/runs/51046574065): GitHub Actions runner with 4 CPUs and no GPU, which also ran the database, the model and k6. 300 cases, 5 users without pauses, 45 s each. No request failed.

| Scenario | Requests/s | p50 | p95 | p99 |
|---|---|---|---|---|
| Search, text only, no cache | 1,116 | 4 ms | 8 ms | 12 ms |
| Search, hybrid, no cache | 15.7 | 305 ms | 376 ms | 429 ms |
| Search, hybrid, with cache | 50.3 | 91 ms | 138 ms | 304 ms |
| MCP `search_similar_cases`, with cache | 53.9 | 88 ms | 133 ms | 153 ms |
| Triage without model, no cache | 7.9 | 623 ms | 765 ms | 949 ms |
| Triage without model, with cache | 41.5 | 116 ms | 168 ms | 204 ms |

- Without cache the time goes to creating the vector of the question on the CPU.
- The questions are 40 and repeat, so the cache almost always hits. Real use repeats less: read these rows as the best case.
- The goal of the SLO, 99% of the searches below 300 ms, was missed by 4 ms with cache and by 129 ms without it.
- Text only finds nothing for 3 of the 40 questions, which shows as 92% in the `found cases` check.
