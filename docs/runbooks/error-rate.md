# High error rate

**Impact:** part of the calls from Claude Code or the importer fail.

## Confirm

1. Open the *Overview* dashboard and find the service and when it started.
2. In APM, filter `env`, `service` and `status:error`. Group by resource: one route or all of them?
3. Follow the trace of one error to the last span that failed. That is the cause; the ones above only repeat it.

## Common causes

| Error | Cause | Fix |
|---|---|---|
| `503 knowledge_unavailable` in triage | `knowledge-api` down or its circuit breaker open | `$DC ps knowledge-api`, read its logs, restart it. The breaker closes by itself after 10 s |
| `500` with `Connection is not available` | database down or connection pool used up | `$DC ps db`; check long queries in `pg_stat_activity` |
| `500` only with `mode=VECTOR` | Ollama down | restart Ollama. Hybrid search keeps working without it |
| Everything fails after a deploy | bad version or migration | compare the `version` tag, go back to the previous image |

## Over when

The rate stays below 2% for 15 minutes.
