package dev.casebase.knowledge.domain.chunk.service;

import java.util.ArrayList;
import java.util.List;

final class TextSplitter {

    static final int MAX_CHARS = 2000;

    private TextSplitter() {
    }

    /** Breaks at a paragraph, a line or a space, in this order. */
    static List<String> split(String text) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        while (text.length() - start > MAX_CHARS) {
            int end = breakPoint(text, start);
            parts.add(text.substring(start, end).strip());
            start = end;
        }
        parts.add(text.substring(start).strip());
        parts.removeIf(String::isEmpty);
        return parts;
    }

    private static int breakPoint(String text, int start) {
        int limit = start + MAX_CHARS;
        for (String separator : new String[] {"\n\n", "\n", " "}) {
            int at = text.lastIndexOf(separator, limit - separator.length());
            if (at > start + MAX_CHARS / 2) {
                return at + separator.length();
            }
        }
        return limit;
    }
}
