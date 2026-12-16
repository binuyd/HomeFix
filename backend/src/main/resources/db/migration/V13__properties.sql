-- Purpose: Store customer-owned properties and their selected map-pin coordinates.
-- Tables affected: property.
-- Date: 2026-12-16

CREATE TABLE property (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    address_line VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    district VARCHAR(100) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    property_type VARCHAR(50) NOT NULL,
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_property_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_property_longitude CHECK (longitude BETWEEN -180 AND 180)
);

CREATE INDEX idx_property_owner_created_at
    ON property(owner_id, created_at DESC);
