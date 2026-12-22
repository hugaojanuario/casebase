package dev.casebase.knowledge.domain.accesskey.repository;

import java.util.Optional;
import java.util.UUID;

import dev.casebase.knowledge.domain.accesskey.AccessKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

public interface AccessKeyRepository extends JpaRepository<AccessKey, UUID> {

    @Query("select k from AccessKey k where k.keyHash = :hash and k.revokedAt is null")
    Optional<AccessKey> findActive(String hash);

    boolean existsByNameIgnoreCaseAndRevokedAtIsNull(String name);

    /** At most one write per minute for each key. */
    @Modifying
    @NativeQuery("""
        update knowledge.access_keys set last_used_at = now()
        where id = :id and (last_used_at is null or last_used_at < now() - interval '1 minute')
        """)
    void touch(UUID id);
}
