CREATE TABLE laptophub.phone_verification_challenges
(
    id UUID PRIMARY KEY,

    user_account_id UUID NOT NULL,

    phone_number VARCHAR(12) NOT NULL,

    otp_hash VARCHAR(64) NOT NULL,

    credential_version BIGINT NOT NULL,

    failed_attempts INTEGER NOT NULL DEFAULT 0,

    issued_at TIMESTAMPTZ NOT NULL,

    expires_at TIMESTAMPTZ NOT NULL,

    used_at TIMESTAMPTZ,

    revoked_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_phone_verification_account
        FOREIGN KEY (user_account_id)
        REFERENCES laptophub.user_accounts(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_phone_verification_number
        CHECK (phone_number ~ '^[+]947[0-9]{8}$'),

    CONSTRAINT chk_phone_verification_hash
        CHECK (otp_hash ~ '^[0-9a-f]{64}$'),

    CONSTRAINT chk_phone_verification_attempts
        CHECK (failed_attempts BETWEEN 0 AND 10),

    CONSTRAINT chk_phone_verification_credential_version
        CHECK (credential_version >= 0),

    CONSTRAINT chk_phone_verification_version
        CHECK (version >= 0),

    CONSTRAINT chk_phone_verification_expiration
        CHECK (expires_at > issued_at),

    CONSTRAINT chk_phone_verification_used_at
        CHECK (used_at IS NULL OR used_at >= issued_at),

    CONSTRAINT chk_phone_verification_revoked_at
        CHECK (revoked_at IS NULL OR revoked_at >= issued_at),

    CONSTRAINT chk_phone_verification_terminal_state
        CHECK (used_at IS NULL OR revoked_at IS NULL)
);

CREATE INDEX idx_phone_verification_account_issued
    ON laptophub.phone_verification_challenges
        (user_account_id, issued_at DESC);

CREATE INDEX idx_phone_verification_expiration
    ON laptophub.phone_verification_challenges
        (expires_at);

CREATE UNIQUE INDEX uq_phone_verification_open_challenge
    ON laptophub.phone_verification_challenges
        (user_account_id)
    WHERE used_at IS NULL
      AND revoked_at IS NULL;