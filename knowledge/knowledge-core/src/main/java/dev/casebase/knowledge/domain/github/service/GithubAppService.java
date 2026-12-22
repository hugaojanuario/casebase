package dev.casebase.knowledge.domain.github.service;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import dev.casebase.commons.exception.BusinessRuleException;
import dev.casebase.knowledge.domain.coderepository.repository.CodeRepositoryRepository;
import dev.casebase.knowledge.domain.github.dtos.GithubAppDto;
import dev.casebase.knowledge.domain.github.dtos.GithubRepositoryDto;
import dev.casebase.knowledge.domain.github.repository.GithubAppRepository;
import dev.casebase.knowledge.domain.github.repository.GithubAppRepository.GithubApp;
import dev.casebase.knowledge.infra.crypto.SecretBox;
import dev.casebase.knowledge.infra.git.GitCredentials;
import dev.casebase.knowledge.infra.github.GithubAppClient;
import dev.casebase.knowledge.infra.github.GithubAppClient.NewApp;
import dev.casebase.knowledge.infra.github.GithubException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Access to private repositories through a GitHub App that belongs to the team and can only read. */
@Service
public class GithubAppService implements GitCredentials {

    private static final Logger log = LoggerFactory.getLogger(GithubAppService.class);
    private static final String HOST = "github.com";

    private final GithubAppRepository apps;
    private final GithubAppClient github;
    private final CodeRepositoryRepository repositories;
    private final SecretBox secrets;

    public GithubAppService(GithubAppRepository apps, GithubAppClient github, CodeRepositoryRepository repositories,
            SecretBox secrets) {
        this.apps = apps;
        this.github = github;
        this.repositories = repositories;
        this.secrets = secrets;
    }

    public GithubAppDto status() {
        return apps.find().map(a -> new GithubAppDto(a.slug(), a.owner())).orElse(GithubAppDto.NONE);
    }

    public GithubAppDto connect(String code) {
        NewApp app;
        try {
            app = github.convert(code);
        } catch (GithubException e) {
            throw explain(e, "GitHub did not accept the code. Connect again.");
        }
        apps.save(new GithubApp(app.id(), app.slug(), app.owner().login(), secrets.close(app.pem())));
        return status();
    }

    /** Only forgets the app here. On GitHub it stays until its owner deletes it. */
    public void disconnect() {
        apps.delete();
    }

    /** Everything that the accounts allowed the app to read. */
    public List<GithubRepositoryDto> repositories() {
        GithubApp app = apps.find().orElseThrow(() -> new BusinessRuleException("GitHub is not connected."));
        String key = open(app);
        Set<String> registered = repositories.findAll().stream().map(r -> r.getName().toLowerCase(Locale.ROOT))
            .collect(Collectors.toSet());
        try {
            return github.installations(app.appId(), key).stream().filter(i -> i.suspendedAt() == null)
                .flatMap(i -> github.repositories(app.appId(), key, i.id()).stream())
                .map(r -> new GithubRepositoryDto(r.fullName(), "https://" + HOST + "/" + r.fullName(), r.hidden(), r.archived(),
                    registered.contains(r.fullName().toLowerCase(Locale.ROOT))))
                .sorted(Comparator.comparing(GithubRepositoryDto::name, String.CASE_INSENSITIVE_ORDER)).toList();
        } catch (GithubException e) {
            throw explain(e, "The app no longer exists on GitHub. Disconnect it and connect again.");
        }
    }

    /** A failure here is not final: a public repository is still read without a token. */
    @Override
    public Optional<String> tokenFor(URI repository) {
        String[] path = repository.getPath() == null ? new String[0] : repository.getPath().replaceFirst("\\.git$", "").split("/");
        if (!HOST.equalsIgnoreCase(repository.getHost()) || path.length != 3) {
            return Optional.empty();
        }
        try {
            return apps.find().flatMap(a -> github.readToken(a.appId(), secrets.open(a.privateKey()), path[1], path[2]));
        } catch (RuntimeException e) {
            log.warn("No GitHub token for {}: {}", repository, e.getMessage());
            return Optional.empty();
        }
    }

    private String open(GithubApp app) {
        try {
            return secrets.open(app.privateKey());
        } catch (IllegalStateException e) {
            throw new BusinessRuleException("The key of the server changed. Disconnect GitHub and connect again.");
        }
    }

    private static BusinessRuleException explain(GithubException e, String refused) {
        log.warn("GitHub request failed", e);
        return new BusinessRuleException(e.refused() ? refused : "GitHub did not answer. Try again.");
    }
}
