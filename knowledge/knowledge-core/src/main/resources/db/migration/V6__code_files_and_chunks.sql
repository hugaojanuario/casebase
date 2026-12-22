CREATE EXTENSION IF NOT EXISTS vector SCHEMA public;

CREATE TABLE code_files (
    id         UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    repo       VARCHAR(200)  NOT NULL,
    path       VARCHAR(1000) NOT NULL,
    language   VARCHAR(30)   NOT NULL,
    symbols    TEXT[]        NOT NULL DEFAULT '{}',
    summary    TEXT,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (repo, path)
);

CREATE TABLE chunks (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    source_type     VARCHAR(20) NOT NULL CHECK (source_type IN ('CASE', 'CODE_FILE')),
    source_id       UUID        NOT NULL,
    content         TEXT        NOT NULL,
    tsv             TSVECTOR    GENERATED ALWAYS AS (bilingual_tsv(plain_text(content))) STORED,
    embedding       public.vector(1024),
    embedding_model VARCHAR(100),
    metadata        JSONB       NOT NULL DEFAULT '{}',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_chunks_source ON chunks (source_type, source_id);
CREATE INDEX ix_chunks_tsv ON chunks USING gin (tsv);
CREATE INDEX ix_chunks_case_embedding ON chunks USING hnsw (embedding public.vector_cosine_ops)
    WHERE source_type = 'CASE';
CREATE INDEX ix_chunks_code_embedding ON chunks USING hnsw (embedding public.vector_cosine_ops)
    WHERE source_type = 'CODE_FILE';
