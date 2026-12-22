package dev.casebase.knowledge.domain.search;

/** Null values mean the query has no vector and only full-text search can answer it. */
public record QueryVector(String literal, String model) {

    public static final QueryVector NONE = new QueryVector(null, null);
}
