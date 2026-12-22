package dev.casebase.knowledge.domain.accesskey.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import dev.casebase.commons.exception.ConflictException;
import dev.casebase.commons.exception.NotFoundException;
import dev.casebase.commons.security.PersonalKeys;
import dev.casebase.knowledge.domain.accesskey.AccessKey;
import dev.casebase.knowledge.domain.accesskey.dtos.CreatedAccessKeyDto;
import dev.casebase.knowledge.domain.accesskey.repository.AccessKeyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccessKeyService implements PersonalKeys {

    private static final int KEY_BYTES = 32;

    private final AccessKeyRepository keys;
    private final SecureRandom random = new SecureRandom();

    public AccessKeyService(AccessKeyRepository keys) {
        this.keys = keys;
    }

    @Transactional(readOnly = true)
    public Page<AccessKey> list(Pageable pageable) {
        return keys.findAll(pageable);
    }

    @Transactional
    public CreatedAccessKeyDto create(String name) {
        String clean = name.strip();
        if (keys.existsByNameIgnoreCaseAndRevokedAtIsNull(clean)) {
            throw new ConflictException("There is already an active key for " + clean + ". Revoke it first.");
        }
        byte[] bytes = new byte[KEY_BYTES];
        random.nextBytes(bytes);
        String key = PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        AccessKey saved = keys.saveAndFlush(new AccessKey(clean, hash(key)));
        return new CreatedAccessKeyDto(saved.getId(), saved.getName(), key);
    }

    @Transactional
    public void revoke(UUID id) {
        keys.findById(id).orElseThrow(() -> new NotFoundException("Access key", id)).revoke();
    }

    @Override
    @Transactional
    public Optional<String> ownerOf(String key) {
        Optional<AccessKey> found = keys.findActive(hash(key));
        found.ifPresent(k -> keys.touch(k.getId()));
        return found.map(AccessKey::getName);
    }

    private static String hash(String key) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(key.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
