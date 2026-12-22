package dev.casebase.knowledge.domain.module.repository;

import java.util.Optional;
import java.util.UUID;

import dev.casebase.knowledge.domain.module.SystemModule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

public interface SystemModuleRepository extends JpaRepository<SystemModule, UUID> {

    @Override
    @EntityGraph(attributePaths = "system")
    Optional<SystemModule> findById(UUID id);

    @EntityGraph(attributePaths = "system")
    @Query("select m from SystemModule m where lower(m.system.name) = lower(:system) and lower(m.name) = lower(:name)")
    Optional<SystemModule> findByNames(String system, String name);

    @EntityGraph(attributePaths = "system")
    @Query("select m from SystemModule m where :systemId is null or m.system.id = :systemId")
    Page<SystemModule> list(UUID systemId, Pageable pageable);

    /** Safe when two imports create the same module at the same time. */
    @Modifying
    @NativeQuery("insert into knowledge.modules (system_id, name) values (:systemId, :name) on conflict do nothing")
    void insertIfMissing(UUID systemId, String name);
}
