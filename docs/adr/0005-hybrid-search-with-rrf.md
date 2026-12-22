# 5. Hybrid search with Reciprocal Rank Fusion

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

Tickets mix exact terms (class names, error codes, `ORA-01400`) with free descriptions in Portuguese or English. Full-text search is precise on the first and blind to synonyms. Vector search is the opposite.

## Decision

Run both and combine them with Reciprocal Rank Fusion: each list adds `weight / (60 + position)` to the score of a case. The top 50 of each side take part. A case is ranked by its best chunk.

In hybrid search the full-text side only looks for exact terms (identifiers, error codes, acronyms) and has weight 0.5. The first version used every word with equal weights, and the evaluation showed it was worse than vector search alone.

When the embedding model is down, hybrid search answers with the full-text side only.

## Alternatives considered

- **Weighted sum of scores:** `ts_rank_cd` and cosine distance have different scales, so weights would need tuning for every dataset.
- **Only vector search:** loses exact identifiers and stops when the model is down.
- **Reranking with a cross-encoder:** likely better quality, but one more model to run. It can be added later on top of this result.

## Measurements

40 questions over 1,878 public cases. Common words add noise, mainly when a Portuguese question meets an English case:

| Variant | recall@5 | MRR@10 |
|---|---|---|
| Full-text only | 0.425 | 0.286 |
| Vector only | 0.975 | 0.867 |
| Hybrid, every word, equal weights (first version) | 0.800 | 0.551 |
| Hybrid, exact terms, weight 0.5 (current) | 0.975 | 0.867 |

The weight was chosen on half of the questions and checked on the other half. This dataset does not show hybrid beating vector search. It is kept because it costs nothing in quality here, still answers when the embedding model is down, and finds a case that was registered seconds ago.

## Consequences

- **Positive:** no weights to tune, and each side can be measured alone with `mode=FULL_TEXT|VECTOR|HYBRID`.
- **Negative:** the score has no absolute meaning; it only orders results.
