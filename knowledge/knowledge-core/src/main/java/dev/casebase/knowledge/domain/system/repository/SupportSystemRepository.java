package dev.casebase.knowledge.domain.system.repository;

import java.util.Optional;
import java.util.UUID;

import dev.casebase.knowledge.domain.system.SupportSystem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

public interface SupportSystemRepository extends JpaRepository<SupportSystem, UUID> {

    Optional<SupportSystem> findByNameIgnoreCase(String name);

    /** Safe when two imports create the same system at the same time. */
    @Modifying
    @NativeQuery("insert into knowledge.systems (name) values (:name) on conflict do nothing")
    void insertIfMissing(String name);
}
