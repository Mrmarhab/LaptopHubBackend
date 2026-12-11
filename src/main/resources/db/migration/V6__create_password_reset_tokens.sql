CREATE TABLE laptophub.password_reset_tokens (

    id UUID PRIMARY KEY,

    user_account_id UUID NOT NULL,

    email VARCHAR(254) NOT NULL,

    token_hash VARCHAR(64) NOT NULL,

    credential_version BIGINT NOT NULL,

    issued_at TIMESTAMPTZ NOT NULL,

    expires_at TIMESTAMPTZ NOT NULL,

    used_at TIMESTAMPTZ,

    revoked_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_password_reset_account
        FOREIGN KEY (user_account_id)
        REFERENCES laptophub.user_accounts(id)
        ON DELETE CASCADE,

    CONSTRAINT uq_password_reset_token_hash
        UNIQUE (token_hash),

    CONSTRAINT chk_password_reset_expiration
        CHECK (expires_at > issued_at),

    CONSTRAINT chk_password_reset_hash
        CHECK (token_hash ~ '^[a-f0-9]{64}$'),

    CONSTRAINT chk_password_reset_credential_version
        CHECK (credential_version >= 0),

    CONSTRAINT chk_password_reset_version
        CHECK (version >= 0),

    CONSTRAINT chk_password_reset_used_at
        CHECK (used_at IS NULL OR used_at >= issued_at),

    CONSTRAINT chk_password_reset_revoked_at
        CHECK (revoked_at IS NULL OR revoked_at >= issued_at),

    CONSTRAINT chk_password_reset_state
        CHECK (used_at IS NULL OR revoked_at IS NULL)
);

CREATE INDEX idx_password_reset_account
    ON laptophub.password_reset_tokens
    (user_account_id, issued_at DESC);

CREATE INDEX idx_password_reset_expiration
    ON laptophub.password_reset_tokens(expires_at);

CREATE UNIQUE INDEX uq_password_reset_open_account
    ON laptophub.password_reset_tokens(user_account_id)
    WHERE used_at IS NULL AND revoked_at IS NULL;