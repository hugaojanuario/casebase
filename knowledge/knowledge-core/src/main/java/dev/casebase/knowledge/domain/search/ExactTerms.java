package dev.casebase.knowledge.domain.search;

import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Identifiers, error codes and acronyms: what full-text search finds better than vectors. In hybrid search the other
 * words only add noise, mainly when the question and the case are in different languages.
 */
public final class ExactTerms {

    /** Each word is tried only from its beginning, or a long one would take quadratic time. */
    private static final Pattern TERM = Pattern.compile("""
        (?<!\\w)\\w+(?:\\.\\w+)+\
        |(?<!\\w)\\w*[a-z][A-Z]\\w*\
        |(?<!\\w)\\w*[A-Za-z0-9]_\\w+\
        |(?<![A-Za-z])[A-Za-z]+-?\\d[\\w-]*\
        |\\b[A-Z]{3,}\\b""");

    private ExactTerms() {
    }

    public static String of(String text) {
        return TERM.matcher(text).results().map(MatchResult::group).distinct().collect(Collectors.joining(" "));
    }
}
