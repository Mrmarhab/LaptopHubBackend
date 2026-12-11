CREATE TABLE laptophub.security_audit_events (
    id UUID PRIMARY KEY,

    user_account_id UUID,

    event_type VARCHAR(60) NOT NULL,

    outcome VARCHAR(20) NOT NULL,

    reason_code VARCHAR(60) NOT NULL,

    ip_address VARCHAR(45),

    trace_id VARCHAR(36),

    occurred_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT chk_security_audit_outcome
        CHECK (
            outcome IN (
                'SUCCESS',
                'FAILURE',
                'DENIED'
            )
        ),

    CONSTRAINT chk_security_audit_event_type
        CHECK (
            event_type ~ '^[A-Z][A-Z0-9_]{0,59}$'
        ),

    CONSTRAINT chk_security_audit_reason
        CHECK (
            reason_code ~ '^[A-Z][A-Z0-9_]{0,59}$'
        )
);

CREATE INDEX idx_security_audit_occurred_at
    ON laptophub.security_audit_events (
        occurred_at DESC
    );

CREATE INDEX idx_security_audit_account
    ON laptophub.security_audit_events (
        user_account_id,
        occurred_at DESC
    )
    WHERE user_account_id IS NOT NULL;

CREATE INDEX idx_security_audit_event_type
    ON laptophub.security_audit_events (
        event_type,
        occurred_at DESC
    );

CREATE INDEX idx_security_audit_trace
    ON laptophub.security_audit_events (
        trace_id
    )
    WHERE trace_id IS NOT NULL;

COMMENT ON TABLE laptophub.security_audit_events
    IS 'Append-only security audit records for LaptopHub';