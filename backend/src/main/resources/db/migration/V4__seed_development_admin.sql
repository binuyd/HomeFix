-- Purpose: Seed the explicitly development-only HomeFix administrator account.
-- Tables affected: users.
-- Date: 2026-12-16

-- This credential is a development default only; override it before first startup with
-- HOMEFIX_ADMIN_PASSWORD_HASH containing a BCrypt hash. The default password is "password".
INSERT INTO users (
    id,
    email,
    password_hash,
    full_name,
    role,
    enabled,
    created_at,
    updated_at
)
VALUES (
    '00000000-0000-4000-8000-000000000001',
    'admin@homefix.local',
    '${admin-password-hash}',
    'HomeFix Development Admin',
    'ADMIN',
    TRUE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
)
ON CONFLICT (email) DO NOTHING;
