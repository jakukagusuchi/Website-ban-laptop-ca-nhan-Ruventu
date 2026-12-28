-- MySQL 8, after 014. Only extend the exact legacy Hibernate constraint.
-- Review any other status CHECK returned by the final query before deployment.
SET @legacy_serial_check = (
  SELECT REPLACE(REPLACE(c.CHECK_CLAUSE, CHAR(92), ''), '_utf8mb4', '')
  FROM information_schema.CHECK_CONSTRAINTS c
  JOIN information_schema.TABLE_CONSTRAINTS t USING (CONSTRAINT_SCHEMA, CONSTRAINT_NAME)
  WHERE c.CONSTRAINT_SCHEMA = DATABASE() AND t.TABLE_NAME = 'so_serial_san_pham'
    AND c.CONSTRAINT_NAME = 'so_serial_san_pham_chk_1' AND t.ENFORCED = 'YES'
);
SET @serial_check_sql = IF(
  BINARY @legacy_serial_check = '(`trang_thai` in (''TRONG_KHO'',''DA_BAN'',''DANG_BAO_HANH'',''LOI'',''GIU_CHO_BAO_HANH'',''DA_THAY_THE_BAO_HANH'',''DA_TRA_NCC'',''DANG_GUI_NCC'',''DA_DOI_NCC''))',
  'ALTER TABLE so_serial_san_pham DROP CHECK so_serial_san_pham_chk_1,
   ADD CONSTRAINT chk_serial_status_014 CHECK (trang_thai IN (''TRONG_KHO'',''DA_BAN'',''DANG_BAO_HANH'',''LOI'',''GIU_CHO_BAO_HANH'',''DA_THAY_THE_BAO_HANH'',''DA_TRA_NCC'',''DANG_GUI_NCC'',''DA_DOI_NCC'',''DA_HUY''))',
  'SELECT ''No matching legacy CHECK. Verify status constraints below.'' AS migration_note'
);
PREPARE extend_serial_check FROM @serial_check_sql;
EXECUTE extend_serial_check;
DEALLOCATE PREPARE extend_serial_check;
SHOW CREATE TABLE so_serial_san_pham;
