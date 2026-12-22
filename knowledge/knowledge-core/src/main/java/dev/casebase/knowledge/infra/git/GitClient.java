package dev.casebase.knowledge.infra.git;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.FileMode;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectLoader;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.transport.CredentialItem;
import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.URIish;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.springframework.stereotype.Component;
import org.springframework.util.FileSystemUtils;

@Component
public class GitClient {

    private static final String TOKEN_USER = "x-access-token";

    private final GitProperties properties;
    private final GitCredentials credentials;

    public GitClient(GitProperties properties, GitCredentials credentials) {
        this.properties = properties;
        this.credentials = credentials;
    }

    /** The commit a branch points to, without downloading anything. */
    public String head(String url, String branch) {
        try {
            Map<String, Ref> refs = Git.lsRemoteRepository().setRemote(url).setCredentialsProvider(credentials(url))
                .setTimeout(timeout()).callAsMap();
            Ref ref = refs.get(branch == null ? Constants.HEAD : Constants.R_HEADS + branch);
            if (ref == null || ref.getObjectId() == null) {
                throw new GitException(branch == null ? "The repository is empty." : "Branch not found: " + branch);
            }
            return ref.getObjectId().name();
        } catch (GitAPIException e) {
            throw failure(e);
        }
    }

    /**
     * Reads the last commit from a temporary bare clone. Without a working tree, links and file names of the repository
     * never touch the disk of the server.
     */
    public void read(String url, String branch, Predicate<String> accepts, int maxBytes, BiConsumer<String, byte[]> file) {
        Path directory = null;
        try {
            directory = Files.createTempDirectory("casebase-git");
            CloneCommand clone = Git.cloneRepository().setURI(url).setDirectory(directory.toFile()).setBare(true)
                .setDepth(1).setNoTags().setCredentialsProvider(credentials(url)).setTimeout(timeout());
            if (branch != null) {
                clone.setBranch(Constants.R_HEADS + branch);
            }
            try (Git git = clone.call()) {
                walk(git.getRepository(), accepts, maxBytes, file);
            }
        } catch (GitAPIException e) {
            throw failure(e);
        } catch (IOException e) {
            throw new GitException("Could not read the repository: " + e.getMessage(), e);
        } finally {
            if (directory != null) {
                FileSystemUtils.deleteRecursively(directory.toFile());
            }
        }
    }

    private static void walk(Repository repository, Predicate<String> accepts, int maxBytes,
            BiConsumer<String, byte[]> file) throws IOException {
        ObjectId head = repository.resolve(Constants.HEAD);
        if (head == null) {
            throw new GitException("The repository is empty.");
        }
        try (RevWalk commits = new RevWalk(repository); TreeWalk tree = new TreeWalk(repository)) {
            tree.addTree(commits.parseCommit(head).getTree());
            tree.setRecursive(true);
            while (tree.next()) {
                FileMode mode = tree.getFileMode(0);
                if ((mode == FileMode.REGULAR_FILE || mode == FileMode.EXECUTABLE_FILE) && accepts.test(tree.getPathString())) {
                    ObjectLoader blob = repository.open(tree.getObjectId(0), Constants.OBJ_BLOB);
                    if (blob.getSize() <= maxBytes) {
                        file.accept(tree.getPathString(), blob.getBytes());
                    }
                }
            }
        }
    }

    private int timeout() {
        return (int) properties.timeout().toSeconds();
    }

    private CredentialsProvider credentials(String url) {
        URI repository = URI.create(url);
        return credentials.tokenFor(repository).map(token -> only(repository.getHost(), TOKEN_USER, token)).orElseGet(() ->
            properties.hasToken() ? only(properties.host(), properties.username().isBlank() ? TOKEN_USER : properties.username(),
                properties.token()) : null);
    }

    private static CredentialsProvider only(String host, String username, String token) {
        return new UsernamePasswordCredentialsProvider(username, token) {
            @Override
            public boolean get(URIish uri, CredentialItem... items) {
                return "https".equals(uri.getScheme()) && host.equalsIgnoreCase(uri.getHost())
                    && super.get(uri, items);
            }
        };
    }

    private static GitException failure(GitAPIException e) {
        String message = String.valueOf(e.getMessage());
        if (message.contains("not authorized") || message.contains("Authentication is required")
                || message.contains("not permitted") || message.contains("not found")) {
            return new GitException("Repository not found or access denied. For a private one, connect GitHub "
                + "or check GIT_HOST, GIT_USERNAME and GIT_TOKEN on the server.", e);
        }
        return new GitException("Git failed: " + message, e);
    }
}
