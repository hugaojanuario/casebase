# 5. Hybrid search with Reciprocal Rank Fusion

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

Tickets mix exact terms (class names, error codes, `ORA-01400`) with free descriptions in Portuguese or English. Full-text search is precise on the first and blind to synonyms. Vector search is the opposite.

## Decision

Run both and combine them with Reciprocal Rank Fusion: each list adds `1 / (60 + position)` to the score of a case. The top 50 of each side take part. A case is ranked by its best chunk.

When the embedding model is down, hybrid search answers with the full-text side only.

## Alternatives considered

- **Weighted sum of scores:** `ts_rank_cd` and cosine distance have different scales, so weights would need tuning for every dataset.
- **Only vector search:** loses exact identifiers and stops when the model is down.
- **Reranking with a cross-encoder:** likely better quality, but one more model to run. It can be added later on top of this result.

## Consequences

- **Positive:** no weights to tune, and each side can be measured alone with `mode=FULL_TEXT|VECTOR|HYBRID`.
- **Negative:** the score has no absolute meaning; it only orders results.
