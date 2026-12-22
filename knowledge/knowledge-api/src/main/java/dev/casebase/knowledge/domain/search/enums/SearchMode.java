package dev.casebase.knowledge.domain.search.enums;

public enum SearchMode {

    FULL_TEXT, VECTOR, HYBRID;

    public boolean usesText() {
        return this != VECTOR;
    }

    public boolean usesVector() {
        return this != FULL_TEXT;
    }
}
