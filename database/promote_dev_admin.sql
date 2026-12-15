-- Controlled development-only SQL script to promote an existing user to ADMIN.
-- This updates only the role column and preserves the existing BCrypt password hash.
-- Do NOT run against production databases without change approval.

USE eco_ev;

UPDATE users
SET role = 'ADMIN',
    updated_at = NOW()
WHERE email = 'ganesh.test@example.com'
  AND role <> 'ADMIN';

SELECT id, name, email, role, active, updated_at
FROM users
WHERE email = 'ganesh.test@example.com';
