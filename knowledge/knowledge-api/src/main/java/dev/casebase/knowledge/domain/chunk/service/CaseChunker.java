package dev.casebase.knowledge.domain.chunk.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dev.casebase.knowledge.domain.chunk.ChunkDraft;
import dev.casebase.knowledge.domain.supportcase.SupportCase;
import org.springframework.stereotype.Component;

/** One chunk per section, each one starting with the title so it makes sense on its own. */
@Component
public class CaseChunker {

    static final int MAX_CHARS = 2000;

    public List<ChunkDraft> chunk(SupportCase c) {
        List<ChunkDraft> chunks = new ArrayList<>();
        add(chunks, c, "symptom", c.getSymptom());
        add(chunks, c, "root_cause", c.getRootCause());
        add(chunks, c, "solution", c.getSolution());
        add(chunks, c, "lessons", c.getLessons());
        return chunks;
    }

    private static void add(List<ChunkDraft> chunks, SupportCase c, String section, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        Map<String, Object> metadata = Map.of("section", section, "stack", c.getStack());
        for (String part : split(text.strip())) {
            chunks.add(new ChunkDraft(c.getId(), c.getTitle() + "\n\n" + part, metadata));
        }
    }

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
