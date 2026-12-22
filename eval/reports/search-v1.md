# Case search

- Dataset: `search-v1.jsonl` (40 items)
- Date: 2026-12-22T05:29:14.609008Z
- note: 1,878 public cases from 4 repositories, bge-m3, MacBook with 8 GB, no cache

| Variant | recall@5 | hit@1 | MRR@10 | p50 ms | p95 ms |
|---|---|---|---|---|---|
| FULL_TEXT | 0.425 | 0.2 | 0.286 | 110 | 282 |
| VECTOR | 0.975 | 0.775 | 0.867 | 620 | 926 |
| HYBRID | 0.975 | 0.775 | 0.867 | 478 | 533 |
