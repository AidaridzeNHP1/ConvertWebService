-- Идемпотентно для MySQL 5.5+ (если колонка уже есть — не падаем)
SET @dbname = DATABASE();
SET @preparedStatement = (SELECT IF(
  (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = @dbname
      AND TABLE_NAME = 'conversions'
      AND COLUMN_NAME = 'result_path'
  ) > 0,
  'SELECT 1',
  'ALTER TABLE conversions ADD COLUMN result_path VARCHAR(512) NULL'
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;
