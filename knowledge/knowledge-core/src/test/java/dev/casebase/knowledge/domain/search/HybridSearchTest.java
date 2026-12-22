package dev.casebase.knowledge.domain.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.FakeEmbeddingClient;
import dev.casebase.knowledge.CoreIntegrationTest;
import dev.casebase.knowledge.domain.chunk.service.IndexingService;
import dev.casebase.knowledge.domain.search.dtos.CaseSearchResultDto;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.domain.search.service.CaseSearchService;
import dev.casebase.knowledge.domain.supportcase.SupportCase;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseRequestDto;
import dev.casebase.knowledge.domain.supportcase.enums.CaseSource;
import dev.casebase.knowledge.domain.supportcase.enums.CaseStatus;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import dev.casebase.knowledge.domain.supportcase.service.SupportCaseService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

@CoreIntegrationTest
class HybridSearchTest {

    @Autowired
    CaseSearchService search;
    @Autowired
    SupportCaseService cases;
    @Autowired
    IndexingService indexing;
    @Autowired
    FakeEmbeddingClient embeddings;
    @Autowired
    JdbcClient jdbc;

    @AfterEach
    void restore() {
        embeddings.down(false);
    }

    SupportCase register(String ref, String title, String symptom, Stack stack) {
        SupportCase c = cases.register(new CaseRequestDto(ref, null, null, List.of(stack), List.of(), null, title, symptom, null,
            "fixed", List.of(), List.of(), null), CaseSource.MANUAL);
        if (!embeddings.isDown()) {
            indexing.indexCase(c.getId());
        }
        return c;
    }

    static String ref() {
        return "S-" + UUID.randomUUID();
    }

    List<String> refs(String query, Stack stack, SearchMode mode) {
        return search.search(query, stack, mode, 5).stream().map(CaseSearchResultDto::externalRef).toList();
    }

    @Test
    void vectorSideFindsWhatTheTextDoesNotSay() {
        String ref = ref();
        register(ref, "Red car", "car", Stack.JAVA);

        assertThat(refs("automobile", null, SearchMode.FULL_TEXT)).doesNotContain(ref);
        assertThat(refs("automobile", null, SearchMode.VECTOR)).contains(ref);
        assertThat(refs("automobile", null, SearchMode.HYBRID)).contains(ref);
        assertThat(refs("automobile", Stack.PHP, SearchMode.HYBRID)).doesNotContain(ref);
    }

    @Test
    void aCaseFoundByBothSidesComesFirst() {
        String both = ref();
        register(both, "Quokka report", "quokka fails with QK-77", Stack.JAVA);
        register(ref(), "Unrelated", "quokka among many other unrelated words in here", Stack.JAVA);

        assertThat(refs("quokka QK-77", null, SearchMode.HYBRID)).first().isEqualTo(both);
    }

    @Test
    void aCaseWaitingForItsVectorsIsStillFound() {
        String ref = ref();
        embeddings.down(true);
        register(ref, "Platypus", "platypus crash", Stack.JAVA);
        embeddings.down(false);

        assertThat(refs("platypus", null, SearchMode.HYBRID)).contains(ref);
    }

    @Test
    void indexesTheCaseAndReplacesOldChunks() {
        String ref = ref();
        SupportCase c = register(ref, "Walrus", "first", Stack.JAVA);
        assertThat(cases.get(c.getId()).getStatus()).isEqualTo(CaseStatus.INDEXED);
        register(ref, "Walrus", "second", Stack.JAVA);

        List<String> chunks = jdbc.sql("select content from chunks where source_id = ?").param(c.getId())
            .query(String.class).list();
        assertThat(chunks).hasSize(2).anyMatch(t -> t.contains("second")).noneMatch(t -> t.contains("first"));
    }

    @Test
    void fallsBackToFullTextWhenTheModelIsDown() {
        embeddings.down(true);
        String ref = ref();
        SupportCase c = register(ref, "Capybara", "capybara crash", Stack.JAVA);

        assertThat(cases.get(c.getId()).getStatus()).isEqualTo(CaseStatus.REGISTERED);
        assertThat(refs("capybara", null, SearchMode.HYBRID)).contains(ref);
        assertThatThrownBy(() -> refs("capybara", null, SearchMode.VECTOR)).hasMessage("model down");
    }
}
