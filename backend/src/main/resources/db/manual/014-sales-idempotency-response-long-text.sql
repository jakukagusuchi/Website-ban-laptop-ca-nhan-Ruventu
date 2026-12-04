SET @sales_idempotency_ddl = IF(
  EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'sales_idempotency'
      AND column_name = 'response_json' AND data_type <> 'longtext'
  ),
  'ALTER TABLE sales_idempotency MODIFY COLUMN response_json LONGTEXT NULL',
  'SELECT 1'
);
PREPARE sales_idempotency_upgrade FROM @sales_idempotency_ddl;
EXECUTE sales_idempotency_upgrade;
DEALLOCATE PREPARE sales_idempotency_upgrade;
