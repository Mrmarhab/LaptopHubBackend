-- ==================================================
-- LaptopHub
-- Phase 03 - Email Verification
-- ==================================================

CREATE TABLE laptophub.email_verification_tokens (

    id UUID NOT NULL,

    user_account_id UUID NOT NULL,

    email VARCHAR(254) NOT NULL,

    token_hash VARCHAR(64) NOT NULL,

    credential_version BIGINT NOT NULL,

    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,

    used_at TIMESTAMP WITH TIME ZONE,

    revoked_at TIMESTAMP WITH TIME ZONE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT pk_email_verification_tokens
        PRIMARY KEY (id),

    CONSTRAINT fk_email_verification_tokens_account
        FOREIGN KEY (user_account_id)
        REFERENCES laptophub.user_accounts (id)
        ON DELETE CASCADE,

    CONSTRAINT uq_email_verification_tokens_hash
        UNIQUE (token_hash),

    CONSTRAINT chk_email_verification_hash
        CHECK (token_hash ~ '^[0-9a-f]{64}$'),

    CONSTRAINT chk_email_verification_credential_version
        CHECK (credential_version >= 0),

    CONSTRAINT chk_email_verification_version
        CHECK (version >= 0),

    CONSTRAINT chk_email_verification_expiration
        CHECK (expires_at > created_at),

    CONSTRAINT chk_email_verification_used_at
        CHECK (
            used_at IS NULL
            OR used_at >= created_at
        ),

    CONSTRAINT chk_email_verification_revoked_at
        CHECK (
            revoked_at IS NULL
            OR revoked_at >= created_at
        ),

    CONSTRAINT chk_email_verification_terminal_state
        CHECK (
            used_at IS NULL
            OR revoked_at IS NULL
        )
);

-- ==================================================
-- INDEXES
-- ==================================================

CREATE INDEX idx_email_verification_account_created
    ON laptophub.email_verification_tokens (
        user_account_id,
        created_at DESC
    );

CREATE INDEX idx_email_verification_expiration
    ON laptophub.email_verification_tokens (
        expires_at
    );

CREATE UNIQUE INDEX uq_email_verification_active_account
    ON laptophub.email_verification_tokens (
        user_account_id
    )
    WHERE used_at IS NULL
      AND revoked_at IS NULL;

-- ==================================================
-- DOCUMENTATION
-- ==================================================

COMMENT ON TABLE laptophub.email_verification_tokens
IS 'Single-use email verification tokens';

COMMENT ON COLUMN laptophub.email_verification_tokens.token_hash
IS 'SHA-256 digest of a secure random verification token';

COMMENT ON COLUMN laptophub.email_verification_tokens.email
IS 'Email address associated with token issuance';

COMMENT ON COLUMN laptophub.email_verification_tokens.credential_version
IS 'Account credential version at token issuance';