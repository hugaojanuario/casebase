CREATE EXTENSION IF NOT EXISTS unaccent SCHEMA public;

-- Generated columns only accept immutable functions; naming the dictionary makes unaccent safe to declare as such.
CREATE FUNCTION plain_text(value TEXT) RETURNS TEXT
    LANGUAGE sql IMMUTABLE PARALLEL SAFE
    RETURN public.unaccent('public.unaccent'::regdictionary, coalesce(value, ''));

CREATE FUNCTION plain_text(value TEXT[]) RETURNS TEXT
    LANGUAGE plpgsql IMMUTABLE PARALLEL SAFE
    AS $$ BEGIN RETURN public.unaccent('public.unaccent'::regdictionary, array_to_string(coalesce(value, '{}'), ' ')); END $$;

-- Cases are written in Portuguese or English, so both stemmers feed the same vector.
CREATE FUNCTION bilingual_tsv(value TEXT) RETURNS TSVECTOR
    LANGUAGE sql IMMUTABLE PARALLEL SAFE
    RETURN to_tsvector('pg_catalog.portuguese'::regconfig, value) || to_tsvector('pg_catalog.english'::regconfig, value);

-- Any term may match; ranking puts the best ones first.
CREATE FUNCTION any_term_query(value TEXT) RETURNS TSQUERY
    LANGUAGE sql STABLE PARALLEL SAFE
    AS $$
    SELECT replace((plainto_tsquery('pg_catalog.portuguese', public.unaccent(value))
        || plainto_tsquery('pg_catalog.english', public.unaccent(value)))::text, '&', '|')::tsquery
    $$;

ALTER TABLE cases ADD COLUMN tsv TSVECTOR GENERATED ALWAYS AS (
    setweight(bilingual_tsv(plain_text(title)), 'A')
    || setweight(bilingual_tsv(plain_text(tags) || ' ' || plain_text(symptom)), 'B')
    || setweight(bilingual_tsv(plain_text(root_cause)), 'C')
    || setweight(bilingual_tsv(plain_text(solution) || ' ' || plain_text(lessons) || ' ' || plain_text(files_changed)), 'D')
) STORED;

CREATE INDEX ix_cases_tsv ON cases USING gin (tsv);

ALTER TABLE saved_queries ADD COLUMN tsv TSVECTOR GENERATED ALWAYS AS (
    setweight(bilingual_tsv(plain_text(title) || ' ' || plain_text(tags)), 'A')
    || setweight(bilingual_tsv(plain_text(description)), 'B')
    || setweight(bilingual_tsv(plain_text(sql)), 'D')
) STORED;

CREATE INDEX ix_saved_queries_tsv ON saved_queries USING gin (tsv);
