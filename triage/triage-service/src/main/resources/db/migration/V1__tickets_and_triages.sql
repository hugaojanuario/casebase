CREATE TABLE tickets (
    id           UUID         PRIMARY KEY,
    description  TEXT         NOT NULL,
    repo         VARCHAR(200),
    source       VARCHAR(20)  NOT NULL,
    external_ref VARCHAR(200),
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL
);

CREATE UNIQUE INDEX ux_tickets_external_ref ON tickets (external_ref);

CREATE TABLE triages (
    id              UUID          PRIMARY KEY,
    ticket_id       UUID          NOT NULL REFERENCES tickets (id),
    predicted_stack VARCHAR(20),
    similar_cases   JSONB         NOT NULL,
    suspect_files   JSONB         NOT NULL,
    probable_cause  TEXT,
    confidence      NUMERIC(4, 3),
    degraded        BOOLEAN       NOT NULL,
    cached          BOOLEAN       NOT NULL,
    model           VARCHAR(100),
    prompt_version  VARCHAR(40),
    input_tokens    INTEGER       NOT NULL,
    output_tokens   INTEGER       NOT NULL,
    latency_ms      BIGINT        NOT NULL,
    cost_usd        NUMERIC(12, 6) NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL,
    updated_at      TIMESTAMPTZ   NOT NULL
);

CREATE INDEX ix_triages_ticket ON triages (ticket_id, created_at DESC);

CREATE TABLE eval_runs (
    id              UUID         PRIMARY KEY,
    dataset_version VARCHAR(100) NOT NULL,
    config          JSONB        NOT NULL,
    metrics         JSONB        NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL
);
