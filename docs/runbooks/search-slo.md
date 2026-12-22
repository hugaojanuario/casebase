# Search SLO burning

**Target:** 99% of the case searches in less than 300 ms, over 30 days.

**Impact:** the assistant feels slow in every ticket.

## Confirm

1. *Overview*: is the p95 high in every `mode`, or only in `VECTOR` and `HYBRID`?
2. Open a slow trace of `GET /cases/search`: is the time in the embedding or in the SQL?

## Common causes

| Sign | Cause | Fix |
|---|---|---|
| Embedding takes hundreds of ms | Redis down, so every query calls the model | restart Redis, check `casebase.cache` with `result:error` |
| Embedding slow and Redis working | new questions while the worker indexes a batch | expected during imports; run them outside working hours |
| SQL slow in every mode | no memory or outdated statistics | `ANALYZE knowledge.chunks;` and check disk reads |
| SQL slow only with vectors | HNSW index not used | `EXPLAIN ANALYZE` of the query; recreate the index if it is missing |

## Over when

The burn rate goes back below 1.
