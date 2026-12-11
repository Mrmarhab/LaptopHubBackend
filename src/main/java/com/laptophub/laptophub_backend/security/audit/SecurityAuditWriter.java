package com.laptophub.laptophub_backend.security.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SecurityAuditWriter {
    private final SecurityAuditEventRepository repository;

    public SecurityAuditWriter(SecurityAuditEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, timeout = 5)
    public void write(SecurityAuditEvent event) {
        repository.save(event);
    }
}
