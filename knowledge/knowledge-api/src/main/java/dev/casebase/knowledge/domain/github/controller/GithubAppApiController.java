package dev.casebase.knowledge.domain.github.controller;

import java.util.List;

import dev.casebase.commons.security.AdminOnly;
import dev.casebase.knowledge.domain.github.dtos.GithubAppDto;
import dev.casebase.knowledge.domain.github.dtos.GithubCodeDto;
import dev.casebase.knowledge.domain.github.dtos.GithubRepositoryDto;
import dev.casebase.knowledge.domain.github.service.GithubAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@AdminOnly
@RestController
@RequestMapping("/github")
@Tag(name = "GitHub")
public class GithubAppApiController {

    private final GithubAppService service;

    public GithubAppApiController(GithubAppService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Tell which GitHub App reads the private repositories")
    GithubAppDto status() {
        return service.status();
    }

    @PostMapping
    @Operation(summary = "Finish the registration of the GitHub App with the code that GitHub sent to the panel")
    GithubAppDto connect(@Valid @RequestBody GithubCodeDto dto) {
        return service.connect(dto.code());
    }

    @GetMapping("/repositories")
    @Operation(summary = "List the repositories that the app may read")
    List<GithubRepositoryDto> repositories() {
        return service.repositories();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Forget the GitHub App")
    void disconnect() {
        service.disconnect();
    }
}
