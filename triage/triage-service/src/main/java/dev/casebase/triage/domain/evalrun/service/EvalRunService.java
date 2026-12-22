package dev.casebase.triage.domain.evalrun.service;

import dev.casebase.triage.domain.evalrun.EvalRun;
import dev.casebase.triage.domain.evalrun.dtos.EvalRunRequestDto;
import dev.casebase.triage.domain.evalrun.repository.EvalRunRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EvalRunService {

    private final EvalRunRepository runs;

    public EvalRunService(EvalRunRepository runs) {
        this.runs = runs;
    }

    @Transactional
    public EvalRun save(EvalRunRequestDto dto) {
        return runs.save(new EvalRun(dto.datasetVersion(), dto.config(), dto.metrics()));
    }

    public Page<EvalRun> list(Pageable pageable) {
        return runs.findAll(pageable);
    }
}
