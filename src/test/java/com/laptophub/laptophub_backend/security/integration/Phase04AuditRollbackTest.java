package com.laptophub.laptophub_backend.security.integration;

import com.laptophub.laptophub_backend.user.audit.AdminAccountAuditWriter;
import com.laptophub.laptophub_backend.user.audit.AdminAccountAction;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class Phase04AuditRollbackTest extends SecurityIntegrationSupport {
    @Autowired AdminAccountAuditWriter writer;
    @Autowired PlatformTransactionManager transactionManager;
    @Test void adminAuditRollsBackWithBusinessTransaction() throws Exception {
        var actor=register();var target=register();jdbc.update("UPDATE laptophub.user_accounts SET role='ADMIN' WHERE id=?",actor.id());
        new TransactionTemplate(transactionManager).executeWithoutResult(tx->{
            jdbc.update("UPDATE laptophub.user_accounts SET enabled=false WHERE id=?",target.id());
            writer.record(actor.id(),target.id(),AdminAccountAction.ACCOUNT_DISABLED);tx.setRollbackOnly();
        });
        assertTrue(jdbc.queryForObject("SELECT enabled FROM laptophub.user_accounts WHERE id=?",Boolean.class,target.id()));
        assertEquals(0L,jdbc.queryForObject("SELECT count(*) FROM laptophub.admin_account_audit_events WHERE actor_account_id=? AND target_account_id=?",Long.class,actor.id(),target.id()));
        assertEquals(0L,jdbc.queryForObject("SELECT count(*) FROM laptophub.security_audit_events WHERE user_account_id=? AND event_type='ACCOUNT_DISABLED'",Long.class,actor.id()));
    }
    @Test void writerRequiresExistingTransaction() throws Exception {
        var a=register();var b=register();assertThrows(org.springframework.transaction.IllegalTransactionStateException.class,()->writer.record(a.id(),b.id(),AdminAccountAction.ACCOUNT_DISABLED));
    }
    @Test void migrationV13AndIndexesExist() {
        assertEquals(1L,jdbc.queryForObject("SELECT count(*) FROM laptophub.flyway_schema_history WHERE version='13' AND success",Long.class));
        assertEquals(4L,jdbc.queryForObject("SELECT count(*) FROM pg_indexes WHERE schemaname='laptophub' AND indexname IN ('idx_admin_audit_actor_time','idx_admin_audit_target_time','idx_managed_users_created','idx_managed_users_role_enabled_created')",Long.class));
    }
}
