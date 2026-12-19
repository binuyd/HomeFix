-- Purpose: Create repair_request and repair_photo tables for the repair request lifecycle.
-- Tables affected: repair_request, repair_photo.
-- Date: 2026-12-19

CREATE TABLE repair_request (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL REFERENCES users(id),
    property_id UUID NOT NULL REFERENCES property(id),
    asset_id UUID REFERENCES asset(id),
    category_id UUID NOT NULL REFERENCES service_category(id),
    technician_id UUID NOT NULL REFERENCES technician_profile(id),
    title VARCHAR(160) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    preferred_window VARCHAR(160),
    is_warranty_claim BOOLEAN NOT NULL DEFAULT FALSE,
    warranty_claim_of_id UUID REFERENCES repair_request(id),
    cancel_reason TEXT,
    decline_reason TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_repair_request_customer_created_at
    ON repair_request(customer_id, created_at DESC);

CREATE INDEX idx_repair_request_technician_created_at
    ON repair_request(technician_id, created_at DESC);

CREATE TABLE repair_photo (
    id UUID PRIMARY KEY,
    repair_request_id UUID NOT NULL REFERENCES repair_request(id) ON DELETE CASCADE,
    storage_key VARCHAR(255) NOT NULL,
    kind VARCHAR(16) NOT NULL,
    uploaded_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_repair_photo_kind CHECK (kind IN ('REQUEST', 'BEFORE', 'AFTER'))
);

CREATE INDEX idx_repair_photo_request_kind_created_at
    ON repair_photo(repair_request_id, kind, created_at ASC);
