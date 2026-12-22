package dev.casebase.knowledge.infra.git;

import java.net.URI;
import java.util.Optional;

/** Another source of access besides GIT_TOKEN. */
public interface GitCredentials {

    /** A token for this repository and no other. */
    Optional<String> tokenFor(URI repository);
}
