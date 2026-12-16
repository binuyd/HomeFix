-- Purpose: Correct the development seed hash only when the original default is present.
-- Tables affected: users.
-- Date: 2026-12-16

UPDATE users
SET password_hash = '${admin-password-hash}',
    updated_at = CURRENT_TIMESTAMP
WHERE email = 'admin@homefix.local'
  AND password_hash = '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy';
