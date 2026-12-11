package com.laptophub.laptophub_backend.security.audit;

import org.springframework.data.repository.Repository;
import java.util.Optional;
import java.util.UUID;

/** Deliberately exposes no delete or bulk-update methods. */
public interface SecurityAuditEventRepository
        extends Repository<SecurityAuditEvent, UUID> {
    <S extends SecurityAuditEvent> S save(S event);
    Optional<SecurityAuditEvent> findById(UUID id);
    long count();
}
