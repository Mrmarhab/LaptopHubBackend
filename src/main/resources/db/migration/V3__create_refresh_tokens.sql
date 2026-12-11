-- ==================================================
-- LaptopHub
-- Phase 03 - Refresh Token Rotation
-- ==================================================

-- ==================================================
-- REFRESH SESSIONS
-- ==================================================

CREATE TABLE laptophub.refresh_sessions (

    id UUID NOT NULL,

    user_account_id UUID NOT NULL,

    credential_version BIGINT NOT NULL,

    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,

    revoked_at TIMESTAMP WITH TIME ZONE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT pk_refresh_sessions
        PRIMARY KEY (id),

    CONSTRAINT fk_refresh_sessions_user
        FOREIGN KEY (user_account_id)
        REFERENCES laptophub.user_accounts (id)
        ON DELETE CASCADE,

    CONSTRAINT chk_refresh_sessions_credential_version
        CHECK (credential_version >= 0),

    CONSTRAINT chk_refresh_sessions_version
        CHECK (version >= 0),

    CONSTRAINT chk_refresh_sessions_expiration
        CHECK (expires_at > created_at),

    CONSTRAINT chk_refresh_sessions_revocation
        CHECK (
            revoked_at IS NULL
            OR revoked_at >= created_at
        )

);

-- ==================================================
-- REFRESH TOKENS
-- ==================================================

CREATE TABLE laptophub.refresh_tokens (

    id UUID NOT NULL,

    session_id UUID NOT NULL,

    token_hash VARCHAR(64) NOT NULL,

    used_at TIMESTAMP WITH TIME ZONE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT pk_refresh_tokens
        PRIMARY KEY (id),

    CONSTRAINT fk_refresh_tokens_session
        FOREIGN KEY (session_id)
        REFERENCES laptophub.refresh_sessions (id)
        ON DELETE CASCADE,

    CONSTRAINT uq_refresh_tokens_hash
        UNIQUE (token_hash),

    CONSTRAINT chk_refresh_tokens_hash
        CHECK (token_hash ~ '^[0-9a-f]{64}$'),

    CONSTRAINT chk_refresh_tokens_version
        CHECK (version >= 0),

    CONSTRAINT chk_refresh_tokens_used_at
        CHECK (
            used_at IS NULL
            OR used_at >= created_at
        )

);

-- ==================================================
-- INDEXES
-- ==================================================

CREATE INDEX idx_refresh_sessions_user
    ON laptophub.refresh_sessions (user_account_id);

CREATE INDEX idx_refresh_sessions_expiration
    ON laptophub.refresh_sessions (expires_at);

CREATE INDEX idx_refresh_tokens_session
    ON laptophub.refresh_tokens (session_id);

-- Only one unused token per session

CREATE UNIQUE INDEX uq_refresh_tokens_active_session
    ON laptophub.refresh_tokens (session_id)
    WHERE used_at IS NULL;

-- ==================================================
-- DOCUMENTATION
-- ==================================================

COMMENT ON TABLE laptophub.refresh_sessions
IS 'Refresh token sessions with absolute expiration and revocation';

COMMENT ON TABLE laptophub.refresh_tokens
IS 'Hashed refresh tokens retained for rotation and replay detection';

COMMENT ON COLUMN laptophub.refresh_tokens.token_hash
IS 'SHA-256 digest of a securely generated random refresh token';