package dev.casebase.knowledge.domain.chunk.service;

import static org.assertj.core.api.Assertions.assertThat;

import dev.casebase.knowledge.domain.chunk.ChunkDraft;
import dev.casebase.knowledge.domain.document.Document;
import org.junit.jupiter.api.Test;

class DocumentChunkerTest {

    @Test
    void breaksAtHeadingsButKeepsShortSectionsTogether() {
        String longText = "word ".repeat(60).strip();
        Document d = new Document("acme/shop", "docs/a.md");
        d.write("Guide", "# Guide\n\n## One\n" + longText + "\n## Two\n```\n# not a heading\n```\n" + longText, null);

        assertThat(new DocumentChunker().chunk(d)).extracting(ChunkDraft::content).containsExactly(
            "Guide\nacme/shop/docs/a.md\n\n# Guide\n\n## One\n" + longText,
            "Guide\nacme/shop/docs/a.md\n\n## Two\n```\n# not a heading\n```\n" + longText);
    }
}
