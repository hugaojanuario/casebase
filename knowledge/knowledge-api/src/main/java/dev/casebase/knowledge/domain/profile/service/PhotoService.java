package dev.casebase.knowledge.domain.profile.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

import dev.casebase.commons.exception.BusinessRuleException;
import dev.casebase.commons.security.Caller;
import dev.casebase.knowledge.domain.profile.dtos.PhotoDto;
import dev.casebase.knowledge.domain.profile.repository.PhotoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PhotoService {

    /** The panel sends a small square, much below this. */
    private static final int MAX_BYTES = 512 * 1024;

    private final PhotoRepository photos;

    public PhotoService(PhotoRepository photos) {
        this.photos = photos;
    }

    @Transactional(readOnly = true)
    public Optional<PhotoDto> find(Caller caller) {
        return photos.find(ownerOf(caller));
    }

    @Transactional
    public void save(Caller caller, byte[] content) {
        if (content.length > MAX_BYTES) {
            throw new BusinessRuleException("The photo must have at most 512 KB.");
        }
        photos.save(ownerOf(caller), new PhotoDto(typeOf(content), content));
    }

    @Transactional
    public void delete(Caller caller) {
        photos.delete(ownerOf(caller));
    }

    private static String ownerOf(Caller caller) {
        return caller.admin() ? "admin" : "key:" + caller.name().toLowerCase(Locale.ROOT);
    }

    /** Read from the content: the type that the client declares proves nothing. */
    private static String typeOf(byte[] content) {
        String start = new String(content, 0, Math.min(content.length, 12), StandardCharsets.ISO_8859_1);
        if (start.startsWith("\u00ff\u00d8\u00ff")) {
            return "image/jpeg";
        }
        if (start.startsWith("\u0089PNG\r\n")) {
            return "image/png";
        }
        if (start.startsWith("RIFF") && start.endsWith("WEBP")) {
            return "image/webp";
        }
        throw new BusinessRuleException("The photo must be a JPEG, PNG or WebP image.");
    }
}
