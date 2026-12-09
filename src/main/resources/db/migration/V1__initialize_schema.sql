-- ==========================================================
-- LaptopHub Database Migration
-- Version: V1
-- Description: Initialize and verify application schema
-- ==========================================================

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.schemata
        WHERE schema_name = 'laptophub'
    ) THEN
        RAISE EXCEPTION 'LaptopHub schema does not exist';
    END IF;
END;
$$;

COMMENT ON SCHEMA laptophub
IS 'LaptopHub e-commerce application schema';