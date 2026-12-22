CREATE TABLE table_schemas (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    database_kind VARCHAR(20)  NOT NULL CHECK (database_kind IN ('ORACLE', 'SQLSERVER', 'POSTGRES')),
    owner         VARCHAR(128) NOT NULL,
    table_name    VARCHAR(128) NOT NULL,
    columns       JSONB        NOT NULL,
    description   TEXT,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (database_kind, owner, table_name)
);

CREATE INDEX ix_table_schemas_name ON table_schemas (lower(table_name));

CREATE TABLE saved_queries (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    title       VARCHAR(300) NOT NULL,
    dialect     VARCHAR(20)  NOT NULL CHECK (dialect IN ('ORACLE', 'SQLSERVER', 'POSTGRES')),
    sql         TEXT         NOT NULL,
    description TEXT,
    tags        TEXT[]       NOT NULL DEFAULT '{}',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
