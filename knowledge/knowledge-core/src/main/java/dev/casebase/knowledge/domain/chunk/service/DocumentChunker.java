package dev.casebase.knowledge.domain.chunk.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dev.casebase.knowledge.domain.chunk.ChunkDraft;
import dev.casebase.knowledge.domain.document.Document;
import org.springframework.stereotype.Component;

/** One chunk per heading, each one starting with the title and the path so it makes sense on its own. */
@Component
public class DocumentChunker {

    private static final int MIN_CHARS = 200;

    public List<ChunkDraft> chunk(Document d) {
        String header = d.getTitle() + "\n" + (d.getRepo() == null ? "" : d.getRepo() + "/") + d.getPath() + "\n\n";
        Map<String, Object> metadata = d.getRepo() == null ? Map.of() : Map.of("repo", d.getRepo());
        return sections(d.getContent()).stream().flatMap(s -> TextSplitter.split(s).stream())
            .map(part -> new ChunkDraft(d.getId(), header + part, metadata)).toList();
    }

    /** Short sections stay with the next one: a heading alone says little to the model. */
    static List<String> sections(String content) {
        List<String> sections = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean fenced = false;
        for (String line : content.split("\n")) {
            if (line.startsWith("```")) {
                fenced = !fenced;
            }
            if (!fenced && line.matches("#{1,3}\\s.*") && current.length() >= MIN_CHARS) {
                sections.add(current.toString().strip());
                current.setLength(0);
            }
            current.append(line).append('\n');
        }
        sections.add(current.toString().strip());
        sections.removeIf(String::isEmpty);
        return sections;
    }
}
