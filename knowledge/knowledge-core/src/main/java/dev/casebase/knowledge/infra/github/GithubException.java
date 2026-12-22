package dev.casebase.knowledge.infra.github;

public class GithubException extends RuntimeException {

    private final boolean refused;

    GithubException(boolean refused, Throwable cause) {
        super(cause.getMessage(), cause);
        this.refused = refused;
    }

    /** GitHub answered no, so trying again does not help. */
    public boolean refused() {
        return refused;
    }
}
