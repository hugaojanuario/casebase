package dev.casebase.knowledge.domain.admin.dtos;

import java.util.List;

/** What is stored and how this server was configured, without any secret. */
public record StatusDto(ContentDto content, String embeddingModel, List<String> gitHosts, String privateGitHost,
        int redactionTerms) {

    /** The "waiting" ones were saved but are not indexed yet. */
    public record ContentDto(long cases, long casesWaiting, long documents, long documentsWaiting, long repositories,
            long codeFiles, long codeFilesWaiting, long tables, long savedQueries) {
    }
}
