package dev.casebase.triage.infra.github;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Only the listed repositories are heard and commented on, so the service never writes in someone else's project. */
@ConfigurationProperties("casebase.github")
public record GithubProperties(@DefaultValue("https://api.github.com") String url, @DefaultValue("") String webhookSecret,
        @DefaultValue("") String token, @DefaultValue List<String> repos) {

    public boolean accepts(String repo) {
        return repo != null && repos.stream().anyMatch(repo::equalsIgnoreCase);
    }

    public boolean canComment() {
        return !token.isBlank();
    }
}
