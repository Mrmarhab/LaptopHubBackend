-- ==========================================
-- PROVINCES TABLE
-- ==========================================

CREATE TABLE laptophub.provinces (

    id SMALLINT PRIMARY KEY,

    code VARCHAR(10) NOT NULL UNIQUE,

    name VARCHAR(100) NOT NULL UNIQUE
);


-- ==========================================
-- DISTRICTS TABLE
-- ==========================================

CREATE TABLE laptophub.districts (

    id SMALLINT PRIMARY KEY,

    province_id SMALLINT NOT NULL
        REFERENCES laptophub.provinces(id)
        ON DELETE RESTRICT,

    code VARCHAR(10) NOT NULL UNIQUE,

    name VARCHAR(100) NOT NULL UNIQUE
);


-- ==========================================
-- INDEXES
-- ==========================================

CREATE INDEX idx_districts_province
    ON laptophub.districts (
        province_id
    );