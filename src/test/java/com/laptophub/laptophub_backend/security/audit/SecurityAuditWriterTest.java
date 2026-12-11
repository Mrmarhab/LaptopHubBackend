package com.laptophub.laptophub_backend.security.audit;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityAuditWriterTest {
    @Test void savesEventThroughRepository() {
        var repository = mock(SecurityAuditEventRepository.class);
        var event = SecurityAuditEvent.create(SecurityEventType.LOGIN_FAILURE, null,
                SecurityAuditReason.INVALID_CREDENTIALS, new SecurityAuditContext(null,null), Instant.now());
        new SecurityAuditWriter(repository).write(event);
        verify(repository).save(event);
    }
    @Test void writerRequiresIndependentTransaction() throws Exception {
        var annotation = SecurityAuditWriter.class.getMethod("write", SecurityAuditEvent.class)
                .getAnnotation(Transactional.class);
        assertNotNull(annotation);
        assertEquals(Propagation.REQUIRES_NEW, annotation.propagation());
    }
}
