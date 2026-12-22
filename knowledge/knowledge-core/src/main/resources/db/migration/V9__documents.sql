-- Anything written about the systems that is not a solved ticket. Files of a repository keep its name in "repo".
CREATE TABLE documents (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    repo          VARCHAR(200),
    path          VARCHAR(500) NOT NULL,
    title         VARCHAR(500) NOT NULL,
    content       TEXT         NOT NULL,
    registered_by VARCHAR(120),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE NULLS NOT DISTINCT (repo, path)
);

ALTER TABLE chunks DROP CONSTRAINT chunks_source_type_check;
ALTER TABLE chunks ADD CONSTRAINT chunks_source_type_check CHECK (source_type IN ('CASE', 'CODE_FILE', 'DOCUMENT'));

CREATE INDEX ix_chunks_document_embedding ON chunks USING hnsw (embedding public.vector_cosine_ops)
    WHERE source_type = 'DOCUMENT';
