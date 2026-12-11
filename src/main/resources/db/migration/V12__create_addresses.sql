-- ==========================================
-- CUSTOMER ADDRESSES TABLE
-- ==========================================

CREATE TABLE laptophub.addresses (

    id UUID PRIMARY KEY,

    user_account_id UUID NOT NULL
        REFERENCES laptophub.user_accounts(id)
        ON DELETE RESTRICT,

    district_id SMALLINT NOT NULL
        REFERENCES laptophub.districts(id)
        ON DELETE RESTRICT,

    label VARCHAR(20) NOT NULL
        CHECK (
            label IN (
                'HOME',
                'OFFICE',
                'OTHER'
            )
        ),

    recipient_name VARCHAR(150) NOT NULL
        CHECK (
            CHAR_LENGTH(BTRIM(recipient_name))
            BETWEEN 2 AND 150
        ),

    contact_phone VARCHAR(12) NOT NULL
        CHECK (
            contact_phone ~ '^\+947[0-9]{8}$'
        ),

    address_line_1 VARCHAR(255) NOT NULL
        CHECK (
            CHAR_LENGTH(BTRIM(address_line_1)) > 0
        ),

    address_line_2 VARCHAR(255),

    city VARCHAR(100) NOT NULL
        CHECK (
            CHAR_LENGTH(BTRIM(city)) > 0
        ),

    postal_code VARCHAR(5) NOT NULL
        CHECK (
            postal_code ~ '^[0-9]{5}$'
        ),

    delivery_instructions VARCHAR(500),

    is_default BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL,

    version BIGINT NOT NULL
        CHECK (version >= 0)
);


-- ==========================================
-- DEFAULT ADDRESS CONSTRAINT
-- ==========================================

CREATE UNIQUE INDEX uq_addresses_default_per_account
    ON laptophub.addresses (
        user_account_id
    )
    WHERE is_default;


-- ==========================================
-- CUSTOMER ADDRESS LOOKUP INDEX
-- ==========================================

CREATE INDEX idx_addresses_account_created
    ON laptophub.addresses (
        user_account_id,
        created_at,
        id
    );


-- ==========================================
-- DISTRICT LOOKUP INDEX
-- ==========================================

CREATE INDEX idx_addresses_district
    ON laptophub.addresses (
        district_id
    );