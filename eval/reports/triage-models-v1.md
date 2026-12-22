# Ticket triage

- Dataset: `triage-v1.jsonl` (60 items)
- Date: 2026-12-22T12:25:57.939123623Z
- note: 60 issues opened after the base was closed; GitHub Actions runner without GPU

| Variant | stack accuracy | files hit@5 | files MRR | degraded | p50 ms | p95 ms | input tokens | output tokens | USD per triage |
|---|---|---|---|---|---|---|---|---|---|
| search only | 0.983 | 0.267 | 0.172 | 1.0 | 2874 | 3796 | 0.0 | 0.0 | 0.0 |
| qwen2.5:3b, prompt v1 | 0.983 | 0.3 | 0.196 | 0.0 | 26653 | 43945 | 1651 | 152 | 0.0 |
| qwen2.5:3b, prompt v2 | 0.983 | 0.267 | 0.199 | 0.0 | 42449 | 73015 | 1736 | 133 | 0.0 |
| llama3.2:3b, prompt v2 | 0.983 | 0.333 | 0.239 | 0.0 | 25018 | 43268 | 1675 | 81 | 0.0 |
