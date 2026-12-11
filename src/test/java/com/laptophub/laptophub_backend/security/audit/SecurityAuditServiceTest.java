package com.laptophub.laptophub_backend.security.audit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.transaction.support.TransactionSynchronization.*;
import static com.laptophub.laptophub_backend.security.audit.SecurityEventType.*;
import static com.laptophub.laptophub_backend.security.audit.SecurityAuditReason.*;

class SecurityAuditServiceTest {
    private SecurityAuditWriter writer;
    private SecurityAuditService service;
    private final UUID id = UUID.randomUUID();

    @BeforeEach void setUp() {
        writer = mock(SecurityAuditWriter.class);
        service = new SecurityAuditService(writer, true);
    }
    @AfterEach void cleanUp() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }
    private void startTransactionSimulation() {
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.initSynchronization();
    }
    private void finish(int status) {
        var callbacks = TransactionSynchronizationManager.getSynchronizations();
        TransactionSynchronizationManager.clearSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(false);
        callbacks.forEach(callback -> callback.afterCompletion(status));
    }
    @Test void writesImmediatelyOutsideTransaction() {
        service.record(LOGIN_SUCCESS, id, COMPLETED);
        verify(writer).write(argThat(e -> e.getEventType() == LOGIN_SUCCESS && id.equals(e.getUserAccountId())));
    }
    @Test void defersSuccessUntilCommit() {
        startTransactionSimulation();
        service.record(LOGIN_SUCCESS, id, COMPLETED);
        verifyNoInteractions(writer);
        finish(STATUS_COMMITTED);
        verify(writer).write(any(SecurityAuditEvent.class));
    }
    @Test void doesNotRecordRolledBackSuccess() {
        startTransactionSimulation();
        service.record(PASSWORD_RESET_SUCCESS, id, COMPLETED);
        finish(STATUS_ROLLED_BACK);
        verifyNoInteractions(writer);
    }
    @Test void retainsFailureAfterRollback() {
        startTransactionSimulation();
        service.record(LOGIN_FAILURE, null, INVALID_CREDENTIALS);
        verifyNoInteractions(writer);
        finish(STATUS_ROLLED_BACK);
        verify(writer).write(argThat(e -> e.getEventType() == LOGIN_FAILURE));
    }
    @Test void retainsDeniedEventAfterRollback() {
        startTransactionSimulation();
        service.record(REFRESH_TOKEN_REUSE, id, TOKEN_REUSE_DETECTED);
        finish(STATUS_ROLLED_BACK);
        verify(writer).write(argThat(e -> e.getOutcome() == SecurityAuditOutcome.DENIED));
    }
    @Test void doesNotClaimSuccessOnUnknownTransactionOutcome() {
        startTransactionSimulation();
        service.record(LOGIN_SUCCESS, id, COMPLETED);
        finish(STATUS_UNKNOWN);
        verifyNoInteractions(writer);
    }
    @Test void doesNotClaimSuccessWithoutSynchronization() {
        TransactionSynchronizationManager.setActualTransactionActive(true);
        service.record(LOGIN_SUCCESS, id, COMPLETED);
        verifyNoInteractions(writer);
    }
    @Test void auditFailureDoesNotReplaceBusinessResponse() {
        doThrow(new IllegalStateException("database unavailable")).when(writer).write(any());
        assertDoesNotThrow(() -> service.record(LOGIN_FAILURE, null, INVALID_CREDENTIALS));
    }
    @Test void metadataIsCapturedBeforeTransactionCompletes() {
        startTransactionSimulation();
        var request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.10");
        service.recordHttp(LOGIN_FAILURE, null, INVALID_CREDENTIALS, request);
        request.setRemoteAddr("192.0.2.20");
        finish(STATUS_ROLLED_BACK);
        verify(writer).write(argThat(e -> "192.0.2.10".equals(e.getIpAddress())));
    }
}
