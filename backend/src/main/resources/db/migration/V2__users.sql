-- Purpose: Create the core users table for authentication and role-based access.
-- Tables affected: users.
-- Date: 2026-12-16

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    phone VARCHAR(32),
    role VARCHAR(32) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_users_role CHECK (role IN ('CUSTOMER', 'TECHNICIAN', 'ADMIN'))
);

CREATE INDEX idx_users_role ON users(role);
