-- SERIAL MAINTENANCE - additive migration, approved: one history table + DA_HUY.
-- Run manually against the intended database BEFORE starting the patched backend.
-- No stock, receipt, payment, existing serial or financial value is rewritten here.

-- The entity uses VARCHAR. Preserve all existing ENUM values if an older database
-- still uses ENUM; add only DA_HUY. Re-running is safe for VARCHAR or extended ENUM.
SET @serial_status_type = (
  SELECT COLUMN_TYPE FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'so_serial_san_pham'
    AND COLUMN_NAME = 'trang_thai'
);
SET @serial_status_default = (
  SELECT COLUMN_DEFAULT FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'so_serial_san_pham'
    AND COLUMN_NAME = 'trang_thai'
);
SET @serial_status_nullable = (
  SELECT IS_NULLABLE FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'so_serial_san_pham'
    AND COLUMN_NAME = 'trang_thai'
);
SET @serial_status_sql = IF(
  LOWER(@serial_status_type) LIKE 'enum(%' AND LOCATE('''DA_HUY''', @serial_status_type) = 0,
  CONCAT('ALTER TABLE so_serial_san_pham MODIFY COLUMN trang_thai ',
         LEFT(@serial_status_type, CHAR_LENGTH(@serial_status_type) - 1), ',''DA_HUY'')',
         IF(@serial_status_nullable = 'YES', ' NULL', ' NOT NULL'),
         IF(@serial_status_default IS NULL, '', CONCAT(' DEFAULT ', QUOTE(@serial_status_default)))),
  'SELECT ''Serial status ready (VARCHAR or ENUM already extended)'' AS migration_note'
);
PREPARE serial_status_stmt FROM @serial_status_sql;
EXECUTE serial_status_stmt;
DEALLOCATE PREPARE serial_status_stmt;

CREATE TABLE IF NOT EXISTS lich_su_serial (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  serial_id BIGINT NOT NULL,
  don_nhap_hang_id BIGINT NULL,
  ma_don_nhap VARCHAR(50) NULL,
  phien_ban_id BIGINT NOT NULL,
  ma_san_pham VARCHAR(255) NOT NULL,
  ten_san_pham VARCHAR(255) NOT NULL,
  ten_phien_ban VARCHAR(255) NOT NULL,
  hanh_dong VARCHAR(20) NOT NULL,
  so_serial_cu VARCHAR(100) NOT NULL,
  so_serial_moi VARCHAR(100) NULL,
  trang_thai_cu VARCHAR(50) NOT NULL,
  trang_thai_moi VARCHAR(50) NOT NULL,
  ly_do VARCHAR(150) NOT NULL,
  nguoi_thuc_hien_id BIGINT NOT NULL,
  ten_nguoi_thuc_hien VARCHAR(255) NOT NULL,
  ngay_thuc_hien DATETIME(6) NOT NULL,
  KEY ix_lich_su_serial_purchase(don_nhap_hang_id, ngay_thuc_hien, id),
  KEY ix_lich_su_serial_device(serial_id, ngay_thuc_hien, id),
  KEY ix_lich_su_serial_actor(nguoi_thuc_hien_id, ngay_thuc_hien, id),
  CONSTRAINT fk_lss_serial FOREIGN KEY(serial_id) REFERENCES so_serial_san_pham(id),
  CONSTRAINT fk_lss_purchase FOREIGN KEY(don_nhap_hang_id) REFERENCES don_nhap_hang(id),
  CONSTRAINT fk_lss_variant FOREIGN KEY(phien_ban_id) REFERENCES phien_ban_san_pham(id),
  CONSTRAINT fk_lss_actor FOREIGN KEY(nguoi_thuc_hien_id) REFERENCES nguoi_dung(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- DA_HUY retains its unique so_serial and its existing foreign-key references.
-- No automatic history purge is installed.
