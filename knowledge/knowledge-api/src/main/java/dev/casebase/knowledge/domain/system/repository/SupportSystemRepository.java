package dev.casebase.knowledge.domain.system.repository;

import java.util.Optional;
import java.util.UUID;

import dev.casebase.knowledge.domain.system.SupportSystem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportSystemRepository extends JpaRepository<SupportSystem, UUID> {

    Optional<SupportSystem> findByNameIgnoreCase(String name);
}
