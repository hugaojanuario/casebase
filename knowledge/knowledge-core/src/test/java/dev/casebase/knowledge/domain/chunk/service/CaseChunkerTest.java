package dev.casebase.knowledge.domain.chunk.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import dev.casebase.knowledge.domain.chunk.ChunkDraft;
import dev.casebase.knowledge.domain.supportcase.SupportCase;
import dev.casebase.knowledge.domain.supportcase.enums.CaseSource;
import org.junit.jupiter.api.Test;

class CaseChunkerTest {

    @Test
    void createsOneChunkPerSectionWithTheTitle() {
        SupportCase c = new SupportCase("X-1", CaseSource.MANUAL);
        c.describe("Title", "symptom text", null, "solution text", " ");

        List<ChunkDraft> chunks = new CaseChunker().chunk(c);
        assertThat(chunks).extracting(ChunkDraft::content)
            .containsExactly("Title\n\nsymptom text", "Title\n\nsolution text");
        assertThat(chunks).extracting(d -> d.metadata().get("section")).containsExactly("symptom", "solution");
    }

    @Test
    void splitsLongTextOnParagraphsWithoutLosingContent() {
        String paragraph = "word ".repeat(150).strip();
        String text = String.join("\n\n", List.of(paragraph, paragraph, paragraph, paragraph, paragraph));

        List<String> parts = TextSplitter.split(text);
        assertThat(parts).hasSizeGreaterThan(1).allSatisfy(p -> assertThat(p).hasSizeLessThanOrEqualTo(2000));
        assertThat(String.join("\n\n", parts)).isEqualTo(text);
    }

    @Test
    void splitsTextWithoutAnySpace() {
        assertThat(TextSplitter.split("x".repeat(4500))).extracting(String::length).containsExactly(2000, 2000, 500);
    }
}
