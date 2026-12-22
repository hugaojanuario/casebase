CREATE TABLE cases (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    external_ref  VARCHAR(200) UNIQUE,
    title         VARCHAR(500) NOT NULL,
    symptom       TEXT         NOT NULL,
    root_cause    TEXT,
    solution      TEXT         NOT NULL,
    lessons       TEXT,
    stack         TEXT[]       NOT NULL DEFAULT '{}',
    module_id     UUID         REFERENCES modules (id),
    tags          TEXT[]       NOT NULL DEFAULT '{}',
    files_changed TEXT[]       NOT NULL DEFAULT '{}',
    status        VARCHAR(20)  NOT NULL CHECK (status IN ('REGISTERED', 'INDEXED')),
    source        VARCHAR(20)  NOT NULL CHECK (source IN ('MANUAL', 'MARKDOWN', 'GITHUB')),
    storage_key   VARCHAR(300),
    resolved_at   DATE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_cases_module ON cases (module_id, resolved_at DESC);
CREATE INDEX ix_cases_stack ON cases USING gin (stack);

CREATE TABLE case_queries (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id     UUID        NOT NULL REFERENCES cases (id) ON DELETE CASCADE,
    dialect     VARCHAR(20),
    sql         TEXT        NOT NULL,
    description TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_case_queries_case ON case_queries (case_id);
