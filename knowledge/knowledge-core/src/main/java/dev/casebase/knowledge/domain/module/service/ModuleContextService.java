package dev.casebase.knowledge.domain.module.service;

import java.util.List;

import dev.casebase.knowledge.domain.module.SystemModule;
import dev.casebase.knowledge.domain.module.dtos.ModuleContextDto;
import dev.casebase.knowledge.domain.module.dtos.ModuleResponseDto;
import dev.casebase.knowledge.domain.supportcase.SupportCase;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseQueryDto;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseSummaryDto;
import dev.casebase.knowledge.domain.supportcase.service.SupportCaseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ModuleContextService {

    private static final int RECENT_CASES = 5;

    private final SystemModuleService modules;
    private final SupportCaseService cases;

    public ModuleContextService(SystemModuleService modules, SupportCaseService cases) {
        this.modules = modules;
        this.cases = cases;
    }

    @Transactional(readOnly = true)
    public ModuleContextDto context(String system, String module) {
        SystemModule m = modules.get(system, module);
        List<SupportCase> recent = cases.recent(m.getId(), RECENT_CASES);
        return new ModuleContextDto(new ModuleResponseDto(m), recent.stream().map(CaseSummaryDto::new).toList(),
            recent.stream().flatMap(c -> c.getQueries().stream()).map(CaseQueryDto::new).toList());
    }
}
