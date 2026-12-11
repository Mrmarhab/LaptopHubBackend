CREATE TABLE laptophub.user_profiles (

    id UUID PRIMARY KEY,

    user_account_id UUID NOT NULL,

    first_name VARCHAR(100) NOT NULL,

    last_name VARCHAR(100) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_user_profiles_account
        FOREIGN KEY (user_account_id)
        REFERENCES laptophub.user_accounts (id)
        ON DELETE RESTRICT,

    CONSTRAINT uq_user_profiles_account
        UNIQUE (user_account_id),

    CONSTRAINT chk_user_profiles_first_name
        CHECK (
            CHAR_LENGTH(first_name) BETWEEN 2 AND 100
            AND first_name = BTRIM(first_name)
            AND first_name !~ '^[[:space:]]*$'
        ),

    CONSTRAINT chk_user_profiles_last_name
        CHECK (
            CHAR_LENGTH(last_name) BETWEEN 2 AND 100
            AND last_name = BTRIM(last_name)
            AND last_name !~ '^[[:space:]]*$'
        ),

    CONSTRAINT chk_user_profiles_version
        CHECK (version >= 0),

    CONSTRAINT chk_user_profiles_timestamps
        CHECK (updated_at >= created_at)
);

COMMENT ON TABLE laptophub.user_profiles
    IS 'Personal profile information for LaptopHub accounts';

COMMENT ON COLUMN laptophub.user_profiles.user_account_id
    IS 'Unique reference to the owning user account';

COMMENT ON COLUMN laptophub.user_profiles.version
    IS 'Optimistic locking version';