package com.laptophub.laptophub_backend.user.audit;


import com.laptophub.laptophub_backend.security.audit.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

/** Durable actor + target record in the same transaction as the account change. */
@Component
public class AdminAccountAuditWriter {
    private final JdbcTemplate jdbc;
    private final SecurityAuditService securityAudit;
    public AdminAccountAuditWriter(JdbcTemplate jdbc, SecurityAuditService securityAudit) {
        this.jdbc = jdbc; this.securityAudit = securityAudit;
    }
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UUID actor, UUID target, AdminAccountAction action) {
        jdbc.update("""
            INSERT INTO laptophub.admin_account_audit_events
              (id, actor_account_id, target_account_id, action, occurred_at)
            VALUES (?, ?, ?, ?, now())
            """, UUID.randomUUID(), actor, target, action.name());
        // Existing security audit stores actor only; the dedicated table records both.
        securityAudit.record(SecurityEventType.valueOf(action.name()), actor, SecurityAuditReason.COMPLETED);
    }
}
