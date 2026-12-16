-- Purpose: Persist technician verification documents as private object-storage references.
-- Tables affected: technician_document.
-- Date: 2026-12-16

CREATE TABLE technician_document (
    id UUID PRIMARY KEY,
    technician_id UUID NOT NULL REFERENCES technician_profile(id) ON DELETE CASCADE,
    type VARCHAR(32) NOT NULL,
    storage_key VARCHAR(1024) NOT NULL UNIQUE,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_technician_document_type
        CHECK (type IN ('NIC', 'CERTIFICATE', 'WORK_PROOF')),
    CONSTRAINT ck_technician_document_status
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE INDEX idx_technician_document_technician
    ON technician_document(technician_id);
