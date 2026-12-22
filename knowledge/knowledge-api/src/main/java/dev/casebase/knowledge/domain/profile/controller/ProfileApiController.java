package dev.casebase.knowledge.domain.profile.controller;

import dev.casebase.commons.security.CallerContext;
import dev.casebase.knowledge.domain.profile.service.PhotoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/profile/photo")
@Tag(name = "Profile")
public class ProfileApiController {

    private final PhotoService photos;

    public ProfileApiController(PhotoService photos) {
        this.photos = photos;
    }

    @GetMapping
    @Operation(summary = "Read the photo of the caller; 204 when there is none")
    ResponseEntity<byte[]> photo() {
        return photos.find(CallerContext.current())
            .map(p -> ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(p.contentType())).body(p.content()))
            .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping(consumes = "image/*")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Replace the photo of the caller")
    void save(@RequestBody byte[] content) {
        photos.save(CallerContext.current(), content);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove the photo of the caller")
    void delete() {
        photos.delete(CallerContext.current());
    }
}
