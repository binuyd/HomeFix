-- Purpose: Create the admin-managed service category catalog.
-- Tables affected: service_category.
-- Date: 2026-12-16

CREATE TABLE service_category (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_service_category_active ON service_category(active);
