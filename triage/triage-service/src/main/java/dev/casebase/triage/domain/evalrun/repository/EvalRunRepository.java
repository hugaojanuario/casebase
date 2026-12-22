package dev.casebase.triage.domain.evalrun.repository;

import java.util.UUID;

import dev.casebase.triage.domain.evalrun.EvalRun;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvalRunRepository extends JpaRepository<EvalRun, UUID> {
}
