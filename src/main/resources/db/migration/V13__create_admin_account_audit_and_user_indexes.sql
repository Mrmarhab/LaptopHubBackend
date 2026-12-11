-- ==================================================
-- LaptopHub
-- Phase 04 - Administrator account audit and indexes
-- ==================================================

CREATE TABLE laptophub.admin_account_audit_events (

    id UUID PRIMARY KEY,

    actor_account_id UUID NOT NULL
        REFERENCES laptophub.user_accounts(id)
        ON DELETE RESTRICT,

    target_account_id UUID NOT NULL
        REFERENCES laptophub.user_accounts(id)
        ON DELETE RESTRICT,

    action VARCHAR(40) NOT NULL
        CHECK (
            action IN (
                'DELIVERY_STAFF_CREATED',
                'ACCOUNT_ENABLED',
                'ACCOUNT_DISABLED'
            )
        ),

    occurred_at TIMESTAMPTZ NOT NULL,

    CHECK (
        actor_account_id <> target_account_id
    )
);


-- ==================================================
-- ADMIN AUDIT INDEXES
-- ==================================================

CREATE INDEX idx_admin_audit_actor_time
    ON laptophub.admin_account_audit_events (
        actor_account_id,
        occurred_at DESC
    );

CREATE INDEX idx_admin_audit_target_time
    ON laptophub.admin_account_audit_events (
        target_account_id,
        occurred_at DESC
    );


-- ==================================================
-- ADMIN USER LISTING INDEXES
-- ==================================================

CREATE INDEX idx_managed_users_created
    ON laptophub.user_accounts (
        created_at DESC,
        id DESC
    )
    WHERE role IN (
        'CUSTOMER',
        'DELIVERY_STAFF'
    );

CREATE INDEX idx_managed_users_role_enabled_created
    ON laptophub.user_accounts (
        role,
        enabled,
        created_at DESC,
        id DESC
    )
    WHERE role IN (
        'CUSTOMER',
        'DELIVERY_STAFF'
    );