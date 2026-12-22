# Ticket triage

- Dataset: `triage-v1.jsonl` (60 items)
- Date: 2026-12-22T10:35:22.431447Z
- note: 60 issues opened after the base was closed; MacBook with 8 GB

| Variant | stack accuracy | files hit@5 | files MRR | degraded | p50 ms | p95 ms | input tokens | output tokens | USD per triage |
|---|---|---|---|---|---|---|---|---|---|
| search only, no code map | 0.983 | 0.167 | 0.124 | 1.0 | 788 | 1042 | 0.0 | 0.0 | 0.0 |
| search only, with code map (text) | 0.983 | 0.233 | 0.155 | 1.0 | 3140 | 5206 | 0.0 | 0.0 | 0.0 |
| search only, with code map, faster query | 0.983 | 0.267 | 0.172 | 1.0 | 765 | 979 | 0.0 | 0.0 | 0.0 |
