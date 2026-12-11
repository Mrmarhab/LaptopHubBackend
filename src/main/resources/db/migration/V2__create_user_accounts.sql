-- ==================================================
-- LaptopHub
-- Phase 03 - User Accounts
-- ==================================================

CREATE TABLE laptophub.user_accounts (

    -- Primary key
    id UUID NOT NULL,

    -- Account credentials
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,

    -- Phone number
    phone_number VARCHAR(12),

    -- Role and status
    role VARCHAR(30) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,

    -- Verification
    email_verified_at TIMESTAMP WITH TIME ZONE,
    phone_verified_at TIMESTAMP WITH TIME ZONE,

    -- Security metadata
    last_login_at TIMESTAMP WITH TIME ZONE,
    credential_version BIGINT NOT NULL DEFAULT 0,

    -- BaseEntity fields
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,

    -- ==============================================
    -- PRIMARY KEY
    -- ==============================================

    CONSTRAINT pk_user_accounts
        PRIMARY KEY (id),

    -- ==============================================
    -- UNIQUE CONSTRAINTS
    -- ==============================================

    CONSTRAINT uq_user_accounts_email
        UNIQUE (email),

    -- ==============================================
    -- CHECK CONSTRAINTS
    -- ==============================================

    CONSTRAINT chk_user_accounts_role
        CHECK (
            role IN (
                'CUSTOMER',
                'ADMIN',
                'DELIVERY_STAFF'
            )
        ),

    CONSTRAINT chk_user_accounts_email_normalized
        CHECK (
            email = LOWER(BTRIM(email))
            AND CHAR_LENGTH(email) > 0
        ),

    CONSTRAINT chk_user_accounts_password_hash
        CHECK (
            CHAR_LENGTH(BTRIM(password_hash)) > 0
        ),

    CONSTRAINT chk_user_accounts_phone_format
        CHECK (
            phone_number IS NULL
            OR phone_number ~ '^[+]947[0-9]{8}$'
        ),

    CONSTRAINT chk_user_accounts_phone_verification
        CHECK (
            phone_verified_at IS NULL
            OR phone_number IS NOT NULL
        ),

    CONSTRAINT chk_user_accounts_credential_version
        CHECK (credential_version >= 0),

    CONSTRAINT chk_user_accounts_version
        CHECK (version >= 0)

);

-- ==================================================
-- TABLE DOCUMENTATION
-- ==================================================

COMMENT ON TABLE laptophub.user_accounts
IS 'Authentication accounts for LaptopHub users';

COMMENT ON COLUMN laptophub.user_accounts.password_hash
IS 'Encoded password hash; never store plaintext passwords';

COMMENT ON COLUMN laptophub.user_accounts.credential_version
IS 'Security credential version for future token invalidation';

COMMENT ON COLUMN laptophub.user_accounts.version
IS 'JPA optimistic locking version';