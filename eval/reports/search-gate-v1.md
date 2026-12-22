# Case search

- Dataset: `search-v1.jsonl` (40 items)
- Date: 2026-12-22T11:30:51.219092784Z
- note: 300 public cases, bge-m3, GitHub Actions runner

| Variant | recall@5 | hit@1 | MRR@10 | p50 ms | p95 ms |
|---|---|---|---|---|---|
| FULL_TEXT | 0.6 | 0.325 | 0.438 | 10 | 17 |
| VECTOR | 1.0 | 0.925 | 0.958 | 154 | 200 |
| HYBRID | 1.0 | 0.925 | 0.958 | 181 | 216 |
