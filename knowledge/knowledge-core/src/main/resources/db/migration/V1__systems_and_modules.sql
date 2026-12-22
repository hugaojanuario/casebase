CREATE TABLE systems (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(120) NOT NULL UNIQUE,
    description TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE modules (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    system_id   UUID         NOT NULL REFERENCES systems (id),
    name        VARCHAR(120) NOT NULL,
    description TEXT,
    stack       TEXT[]       NOT NULL DEFAULT '{}',
    paths       TEXT[]       NOT NULL DEFAULT '{}',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (system_id, name)
);
