ALTER TABLE catalog_services ADD COLUMN IF NOT EXISTS user_id bigint;

UPDATE catalog_services
SET user_id = (
    SELECT id
    FROM users
    WHERE role = 'ADMIN'
    ORDER BY id
    LIMIT 1
)
WHERE user_id IS NULL
  AND EXISTS (
      SELECT 1
      FROM users
      WHERE role = 'ADMIN'
  );
