CREATE TABLE repositories (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(200) NOT NULL UNIQUE,
    url         VARCHAR(500) NOT NULL,
    branch      VARCHAR(200),
    status      VARCHAR(20)  NOT NULL CHECK (status IN ('QUEUED', 'SYNCING', 'READY', 'FAILED')),
    error       VARCHAR(500),
    commit_id   VARCHAR(64),
    code_files  INTEGER      NOT NULL DEFAULT 0,
    documents   INTEGER      NOT NULL DEFAULT 0,
    synced_at   TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Apart from code_files: searches never need the source, and a change in it does not require a new embedding.
CREATE TABLE code_contents (
    code_file_id UUID PRIMARY KEY REFERENCES code_files (id) ON DELETE CASCADE,
    content      TEXT NOT NULL
);
