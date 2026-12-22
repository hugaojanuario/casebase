package dev.casebase.commons.security;

import java.util.Optional;

public interface PersonalKeys {

    String PREFIX = "cb_";

    Optional<String> ownerOf(String key);
}
