package com.laptophub.laptophub_backend.security.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.UUID;

/** Best-effort audit persistence; never changes the business response. */
@Service
public class SecurityAuditService {
    private static final Logger log = LoggerFactory.getLogger(SecurityAuditService.class);
    private final SecurityAuditWriter writer;
    private final boolean storeIp;

    public SecurityAuditService(
            SecurityAuditWriter writer,
            @Value("${app.security.audit.store-ip:true}") boolean storeIp) {
        this.writer = writer;
        this.storeIp = storeIp;
    }

    public void record(SecurityEventType type, UUID accountId,
                       SecurityAuditReason reason) {
        recordHttp(type, accountId, reason, null);
    }

    public void recordHttp(SecurityEventType type, UUID accountId,
                           SecurityAuditReason reason,
                           HttpServletRequest request) {
        try {
            SecurityAuditContext context = SecurityAuditContext.capture(request, storeIp);
            SecurityAuditEvent event = SecurityAuditEvent.create(
                    type, accountId, reason, context, Instant.now());
            if (!TransactionSynchronizationManager.isActualTransactionActive()) {
                persistSafely(event);
                return;
            }
            if (!TransactionSynchronizationManager.isSynchronizationActive()) {
                // Never report a success before its transaction commits.
                log.error("Security audit synchronization unavailable: type={}", type);
                return;
            }
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int status) {
                            if (event.getOutcome() != SecurityAuditOutcome.SUCCESS
                                    || status == STATUS_COMMITTED) {
                                persistSafely(event);
                            }
                        }
                    });
        } catch (RuntimeException exception) {
            log.error("Security audit capture failed: type={}, errorClass={}",
                    type, exception.getClass().getSimpleName());
        }
    }

    private void persistSafely(SecurityAuditEvent event) {
        try {
            // Separate bean: Spring's transaction proxy applies REQUIRES_NEW.
            writer.write(event);
        } catch (RuntimeException exception) {
            // Do not log exception messages, SQL parameters or stack traces here.
            log.error("Security audit persistence failed: type={}, traceId={}, errorClass={}",
                    event.getEventType(), event.getTraceId(),
                    exception.getClass().getSimpleName());
        }
    }
}
