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

ALTER TABLE appointments ADD COLUMN IF NOT EXISTS cancelled BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS cancellation_reason VARCHAR(300);
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS cancelled_at TIMESTAMP;
ALTER TABLE appointments ALTER COLUMN catalog_service_id DROP NOT NULL;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS client_last_name VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS apellido VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS nombre_local VARCHAR(150);
ALTER TABLE users ADD COLUMN IF NOT EXISTS horario_apertura VARCHAR(5);
ALTER TABLE users ADD COLUMN IF NOT EXISTS horario_cierre VARCHAR(5);
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS cancelled_by VARCHAR(20);
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS payment_status VARCHAR(20);
ALTER TABLE appointments ALTER COLUMN payment_status DROP DEFAULT;
UPDATE appointments SET payment_status = 'NONE' WHERE payment_status IS NULL;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS amount_paid NUMERIC(12, 2);
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS payment_method VARCHAR(30);
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS mp_payment_id VARCHAR(64);
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS action_required BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS appointment_id BIGINT;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS transfer_receipt_path VARCHAR(500);
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS has_transfer_receipt BOOLEAN NOT NULL DEFAULT FALSE;