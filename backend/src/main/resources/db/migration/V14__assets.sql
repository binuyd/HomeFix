-- Purpose: Store household assets and their optional warranty expiry dates.
-- Tables affected: asset.
-- Date: 2026-12-16

CREATE TABLE asset (
    id UUID PRIMARY KEY,
    property_id UUID NOT NULL REFERENCES property(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    category VARCHAR(100) NOT NULL,
    brand VARCHAR(120),
    model VARCHAR(120),
    install_date DATE,
    warranty_expiry_date DATE,
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_asset_property_created_at
    ON asset(property_id, created_at DESC);
