-- A stop word of one language is a normal term for the other stemmer ("the" in Portuguese), which polluted the ranking.
CREATE OR REPLACE FUNCTION any_term_query(value TEXT) RETURNS TSQUERY
    LANGUAGE sql STABLE PARALLEL SAFE
    AS $$
    SELECT coalesce(string_agg('''' || replace(replace(stem, '\', '\\'), '''', '''''') || '''', ' | '), '')::tsquery
    FROM (
        SELECT DISTINCT unnest(ts_lexize('pg_catalog.portuguese_stem', public.unaccent(lexeme))
            || ts_lexize('pg_catalog.english_stem', public.unaccent(lexeme))) AS stem
        FROM unnest(to_tsvector('pg_catalog.simple', value))
        WHERE ts_lexize('pg_catalog.portuguese_stem', lexeme) <> '{}'
          AND ts_lexize('pg_catalog.english_stem', lexeme) <> '{}'
    ) stems
    WHERE stem <> ''
    $$;
