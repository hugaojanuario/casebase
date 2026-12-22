# 4. pgvector with our own SQL

- **Status:** Accepted
- **Date:** 2026-12-22

## Context

Semantic search needs a place to store vectors and a way to query them together with full-text search and filters such as the stack. The data is small (thousands of cases, tens of thousands of chunks) and already lives in PostgreSQL.

## Decision

- Vectors live in the `chunks` table, in a `vector(1024)` column, with partial HNSW indexes (cosine distance) for cases and code files.
- Queries are SQL written by hand and run with `JdbcClient`.
- Each chunk stores its `embedding_model`, and every query filters by it: vectors of different models are never compared.
- `hnsw.iterative_scan` is on, because filters are applied after the index scan and could otherwise return too few rows.

## Alternatives considered

- **Spring AI `VectorStore` for pgvector:** less code, but it owns the table and cannot fuse full-text and vector results in one query.
- **Dedicated vector database (Qdrant, OpenSearch):** scales much further, at the cost of another service to run, pay for and keep in sync.

## Consequences

- **Positive:** one database, one transaction, one backup. RDS supports the same extension.
- **Positive:** the ranking is visible in the SQL and can be measured and tuned.
- **Negative:** the dimension is fixed at 1024, so a new model must support it or needs a migration. bge-m3 and Titan Embeddings V2 both do.
