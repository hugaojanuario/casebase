package dev.casebase.commons.security;

/** Who is calling. Only the key of the installation is an administrator; the others belong to people. */
public record Caller(String name, boolean admin) {

    static final Caller INSTALLATION = new Caller("admin", true);
}
