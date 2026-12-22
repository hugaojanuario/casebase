package dev.casebase.knowledge.domain.github.dtos;

/** Null values when GitHub is not connected. The private key never leaves the server. */
public record GithubAppDto(boolean connected, String slug, String owner, String installUrl) {

    public static final GithubAppDto NONE = new GithubAppDto(false, null, null, null);

    public GithubAppDto(String slug, String owner) {
        this(true, slug, owner, "https://github.com/apps/" + slug + "/installations/new");
    }
}
