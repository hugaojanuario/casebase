package dev.casebase.knowledge.domain.coderepository.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import dev.casebase.knowledge.domain.coderepository.CodeRepository;
import dev.casebase.knowledge.domain.coderepository.enums.SyncStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodeRepositoryRepository extends JpaRepository<CodeRepository, UUID> {

    boolean existsByNameIgnoreCase(String name);

    List<CodeRepository> findByStatusIn(Collection<SyncStatus> statuses);
}
