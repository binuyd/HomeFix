-- Purpose: Store each technician account's public profile and administrator verification state.
-- Tables affected: technician_profile.
-- Date: 2026-12-16

CREATE TABLE technician_profile (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    display_name VARCHAR(255) NOT NULL,
    bio TEXT,
    experience_years INTEGER NOT NULL DEFAULT 0,
    verification_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    rejection_reason TEXT,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_technician_profile_experience CHECK (experience_years >= 0),
    CONSTRAINT ck_technician_profile_verification_status
        CHECK (verification_status IN ('PENDING', 'APPROVED', 'REJECTED', 'SUSPENDED'))
);

CREATE INDEX idx_technician_profile_verification_status
    ON technician_profile(verification_status);
