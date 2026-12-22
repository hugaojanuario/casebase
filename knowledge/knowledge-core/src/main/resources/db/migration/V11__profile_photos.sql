-- The owner is "admin" or "key:" and the name of the person, so a new key keeps the photo.
CREATE TABLE profile_photos (
    owner        VARCHAR(130) PRIMARY KEY,
    content_type VARCHAR(30)  NOT NULL,
    content      BYTEA        NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
