-- Only the hash is kept: a key is random, so SHA-256 is enough and lets the database find it by index.
CREATE TABLE access_keys (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name         VARCHAR(120) NOT NULL,
    key_hash     VARCHAR(64)  NOT NULL UNIQUE,
    last_used_at TIMESTAMPTZ,
    revoked_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_access_keys_active_name ON access_keys (lower(name)) WHERE revoked_at IS NULL;

ALTER TABLE cases ADD COLUMN registered_by VARCHAR(120);
