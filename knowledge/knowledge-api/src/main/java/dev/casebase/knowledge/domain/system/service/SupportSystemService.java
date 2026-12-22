package dev.casebase.knowledge.domain.system.service;

import java.util.UUID;

import dev.casebase.knowledge.domain.system.SupportSystem;
import dev.casebase.knowledge.domain.system.dtos.SystemRequestDto;
import dev.casebase.knowledge.domain.system.repository.SupportSystemRepository;
import dev.casebase.knowledge.infra.exception.ConflictException;
import dev.casebase.knowledge.infra.exception.NotFoundException;
import dev.casebase.knowledge.infra.redaction.Redactor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupportSystemService {

    private final SupportSystemRepository systems;
    private final Redactor redactor;

    public SupportSystemService(SupportSystemRepository systems, Redactor redactor) {
        this.systems = systems;
        this.redactor = redactor;
    }

    @Transactional(readOnly = true)
    public Page<SupportSystem> list(Pageable pageable) {
        return systems.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public SupportSystem get(UUID id) {
        return systems.findById(id).orElseThrow(() -> new NotFoundException("System", id));
    }

    @Transactional
    public SupportSystem create(SystemRequestDto dto) {
        String name = redactor.redact(dto.name()).strip();
        if (systems.findByNameIgnoreCase(name).isPresent()) {
            throw new ConflictException("System already exists: " + name);
        }
        return systems.save(new SupportSystem(name, redactor.redact(dto.description())));
    }

    @Transactional
    public SupportSystem findOrCreate(String name) {
        String clean = redactor.redact(name).strip();
        return systems.findByNameIgnoreCase(clean).orElseGet(() -> {
            systems.insertIfMissing(clean);
            return systems.findByNameIgnoreCase(clean).orElseThrow();
        });
    }
}
