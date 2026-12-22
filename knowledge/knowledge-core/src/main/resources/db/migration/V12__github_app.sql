-- The GitHub App of this installation. There is at most one, and its private key is encrypted.
CREATE TABLE github_app (
    id          BOOLEAN      PRIMARY KEY DEFAULT TRUE CHECK (id),
    app_id      BIGINT       NOT NULL,
    slug        VARCHAR(100) NOT NULL,
    owner       VARCHAR(100) NOT NULL,
    private_key TEXT         NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
