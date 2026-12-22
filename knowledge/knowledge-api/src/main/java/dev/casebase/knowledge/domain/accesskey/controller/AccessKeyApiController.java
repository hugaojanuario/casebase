package dev.casebase.knowledge.domain.accesskey.controller;

import java.net.URI;
import java.util.UUID;

import dev.casebase.commons.dto.PageDto;
import dev.casebase.commons.security.AdminOnly;
import dev.casebase.commons.security.CallerContext;
import dev.casebase.knowledge.domain.accesskey.dtos.AccessKeyRequestDto;
import dev.casebase.knowledge.domain.accesskey.dtos.AccessKeyResponseDto;
import dev.casebase.knowledge.domain.accesskey.dtos.CallerDto;
import dev.casebase.knowledge.domain.accesskey.dtos.CreatedAccessKeyDto;
import dev.casebase.knowledge.domain.accesskey.service.AccessKeyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/access-keys")
@Tag(name = "Access keys")
public class AccessKeyApiController {

    private final AccessKeyService service;

    public AccessKeyApiController(AccessKeyService service) {
        this.service = service;
    }

    @GetMapping("/me")
    @Operation(summary = "Tell who owns the key of this request")
    CallerDto me() {
        return new CallerDto(CallerContext.current());
    }

    @AdminOnly
    @GetMapping
    @Operation(summary = "List the keys, never their values")
    PageDto<AccessKeyResponseDto> list(@ParameterObject
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageDto.of(service.list(pageable), AccessKeyResponseDto::new);
    }

    @AdminOnly
    @PostMapping
    @Operation(summary = "Create the key of a person; it is shown only once")
    ResponseEntity<CreatedAccessKeyDto> create(@Valid @RequestBody AccessKeyRequestDto dto) {
        CreatedAccessKeyDto created = service.create(dto.name());
        return ResponseEntity.created(URI.create("/access-keys/" + created.id())).body(created);
    }

    @AdminOnly
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Revoke a key")
    void revoke(@PathVariable UUID id) {
        service.revoke(id);
    }
}
