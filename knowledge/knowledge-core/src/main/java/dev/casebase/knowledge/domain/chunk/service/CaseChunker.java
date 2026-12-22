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
        for (String part : TextSplitter.split(text.strip())) {
            chunks.add(new ChunkDraft(c.getId(), c.getTitle() + "\n\n" + part, metadata));
        }
    }
}
