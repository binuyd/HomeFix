-- Purpose: Link technician profiles to the service categories they offer.
-- Tables affected: technician_category.
-- Date: 2026-12-16

CREATE TABLE technician_category (
    id UUID PRIMARY KEY,
    technician_id UUID NOT NULL REFERENCES technician_profile(id) ON DELETE CASCADE,
    category_id UUID NOT NULL REFERENCES service_category(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_technician_category_pair UNIQUE (technician_id, category_id)
);

CREATE INDEX idx_technician_category_category
    ON technician_category(category_id);
