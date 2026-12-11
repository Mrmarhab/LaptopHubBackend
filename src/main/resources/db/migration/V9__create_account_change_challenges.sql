CREATE TABLE laptophub.account_change_challenges (

    id UUID PRIMARY KEY,

    user_account_id UUID NOT NULL
        REFERENCES laptophub.user_accounts(id)
        ON DELETE RESTRICT,

    change_type VARCHAR(30) NOT NULL
        CHECK (
            change_type IN (
                'EMAIL_CHANGE',
                'PHONE_CHANGE'
            )
        ),

    target_value VARCHAR(254) NOT NULL
        CHECK (LENGTH(TRIM(target_value)) > 0),

    secret_hash VARCHAR(64) NOT NULL
        CHECK (secret_hash ~ '^[0-9a-f]{64}$'),

    credential_version BIGINT NOT NULL
        CHECK (credential_version >= 0),

    failed_attempts INTEGER NOT NULL DEFAULT 0
        CHECK (failed_attempts BETWEEN 0 AND 5),

    issued_at TIMESTAMPTZ NOT NULL,

    expires_at TIMESTAMPTZ NOT NULL
        CHECK (expires_at > issued_at),

    used_at TIMESTAMPTZ,

    revoked_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL,

    version BIGINT NOT NULL
        CHECK (version >= 0),

    CHECK (
        used_at IS NULL
        OR revoked_at IS NULL
    )
);

-- Prevent multiple open challenges of the same type.

CREATE UNIQUE INDEX uq_account_change_open
    ON laptophub.account_change_challenges (
        user_account_id,
        change_type
    )
    WHERE used_at IS NULL
      AND revoked_at IS NULL;

-- Optimize latest challenge retrieval.

CREATE INDEX idx_account_change_latest
    ON laptophub.account_change_challenges (
        user_account_id,
        change_type,
        issued_at DESC
    );

-- Optimize expired challenge cleanup.

CREATE INDEX idx_account_change_expiry
    ON laptophub.account_change_challenges (
        expires_at
    );