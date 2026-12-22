package dev.casebase.knowledge.domain.module.service;

import java.util.UUID;

import dev.casebase.knowledge.domain.module.SystemModule;
import dev.casebase.knowledge.domain.module.dtos.ModuleRequestDto;
import dev.casebase.knowledge.domain.module.repository.SystemModuleRepository;
import dev.casebase.knowledge.domain.system.service.SupportSystemService;
import dev.casebase.knowledge.infra.exception.NotFoundException;
import dev.casebase.knowledge.infra.redaction.Redactor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemModuleService {

    private final SystemModuleRepository modules;
    private final SupportSystemService systems;
    private final Redactor redactor;

    public SystemModuleService(SystemModuleRepository modules, SupportSystemService systems, Redactor redactor) {
        this.modules = modules;
        this.systems = systems;
        this.redactor = redactor;
    }

    @Transactional(readOnly = true)
    public Page<SystemModule> list(UUID systemId, Pageable pageable) {
        return modules.list(systemId, pageable);
    }

    @Transactional(readOnly = true)
    public SystemModule get(UUID id) {
        return modules.findById(id).orElseThrow(() -> new NotFoundException("Module", id));
    }

    @Transactional(readOnly = true)
    public SystemModule get(String system, String name) {
        return modules.findByNames(system.strip(), name.strip())
            .orElseThrow(() -> new NotFoundException("Module", system + "/" + name));
    }

    /** Creates the module or replaces the description of an existing one, so it can be registered again. */
    @Transactional
    public SystemModule register(ModuleRequestDto dto) {
        SystemModule m = findOrCreate(dto.system(), dto.name());
        m.describe(redactor.redact(dto.description()), dto.stack(), redactor.redact(dto.paths()));
        return m;
    }

    @Transactional
    public SystemModule findOrCreate(String system, String name) {
        String clean = redactor.redact(name).strip();
        String cleanSystem = redactor.redact(system).strip();
        return modules.findByNames(cleanSystem, clean).orElseGet(() -> {
            modules.insertIfMissing(systems.findOrCreate(system).getId(), clean);
            return modules.findByNames(cleanSystem, clean).orElseThrow();
        });
    }
}
