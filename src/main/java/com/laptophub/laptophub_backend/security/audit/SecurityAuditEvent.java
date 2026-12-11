package com.laptophub.laptophub_backend.security.audit;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "security_audit_events", schema = "laptophub")
public class SecurityAuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_account_id", updatable = false)
    private UUID userAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 60, updatable = false)
    private SecurityEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private SecurityAuditOutcome outcome;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason_code", nullable = false, length = 60, updatable = false)
    private SecurityAuditReason reasonCode;

    @Column(name = "ip_address", length = 45, updatable = false)
    private String ipAddress;

    @Column(name = "trace_id", length = 36, updatable = false)
    private String traceId;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected SecurityAuditEvent() {
        // JPA only.
    }

    public static SecurityAuditEvent create(
            SecurityEventType type, UUID accountId,
            SecurityAuditReason reason, SecurityAuditContext context,
            Instant occurredAt) {
        Objects.requireNonNull(context);
        SecurityAuditEvent event = new SecurityAuditEvent();
        event.userAccountId = accountId;
        event.eventType = Objects.requireNonNull(type);
        event.outcome = type.getOutcome();
        event.reasonCode = Objects.requireNonNull(reason);
        event.ipAddress = context.ipAddress();
        event.traceId = context.traceId();
        event.occurredAt = Objects.requireNonNull(occurredAt);
        return event;
    }

    public UUID getId() { return id; }
    public UUID getUserAccountId() { return userAccountId; }
    public SecurityEventType getEventType() { return eventType; }
    public SecurityAuditOutcome getOutcome() { return outcome; }
    public SecurityAuditReason getReasonCode() { return reasonCode; }
    public String getIpAddress() { return ipAddress; }
    public String getTraceId() { return traceId; }
    public Instant getOccurredAt() { return occurredAt; }
}
