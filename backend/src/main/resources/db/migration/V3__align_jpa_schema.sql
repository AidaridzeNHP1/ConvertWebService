-- Привести существующую БД (role_id/status_id/provider_id) к JPA: role, status, provider (VARCHAR enum)

SET @db = DATABASE();

-- ========== users: role ==========
SET @stmt = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'users' AND COLUMN_NAME = 'role') > 0,
  'SELECT 1',
  'ALTER TABLE users ADD COLUMN role VARCHAR(50) NULL'
));
PREPARE s FROM @stmt;
EXECUTE s;
DEALLOCATE PREPARE s;

SET @has_rid = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'users' AND COLUMN_NAME = 'role_id');
SET @upd = IF(@has_rid > 0,
  'UPDATE users u INNER JOIN user_roles r ON u.role_id = r.id SET u.role = r.name WHERE u.role IS NULL',
  'SELECT 1');
PREPARE u FROM @upd;
EXECUTE u;
DEALLOCATE PREPARE u;

SET @fkname = (SELECT CONSTRAINT_NAME FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'users'
    AND COLUMN_NAME = 'role_id' AND REFERENCED_TABLE_NAME IS NOT NULL LIMIT 1);
SET @dropfk = IF(@fkname IS NOT NULL, CONCAT('ALTER TABLE users DROP FOREIGN KEY `', @fkname, '`'), 'SELECT 1');
PREPARE df FROM @dropfk;
EXECUTE df;
DEALLOCATE PREPARE df;

SET @stmt2 = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'users' AND COLUMN_NAME = 'role_id') > 0,
  'ALTER TABLE users DROP COLUMN role_id',
  'SELECT 1'));
PREPARE s2 FROM @stmt2;
EXECUTE s2;
DEALLOCATE PREPARE s2;

ALTER TABLE users MODIFY COLUMN role VARCHAR(50) NOT NULL;

-- ========== documents: status ==========
SET @stmt = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'documents' AND COLUMN_NAME = 'status') > 0,
  'SELECT 1',
  'ALTER TABLE documents ADD COLUMN status VARCHAR(50) NULL'
));
PREPARE s FROM @stmt;
EXECUTE s;
DEALLOCATE PREPARE s;

SET @has_sid = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'documents' AND COLUMN_NAME = 'status_id');
SET @upd = IF(@has_sid > 0,
  'UPDATE documents d INNER JOIN document_statuses s ON d.status_id = s.id SET d.status = s.name WHERE d.status IS NULL',
  'SELECT 1');
PREPARE u FROM @upd;
EXECUTE u;
DEALLOCATE PREPARE u;

SET @fkname = (SELECT CONSTRAINT_NAME FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'documents'
    AND COLUMN_NAME = 'status_id' AND REFERENCED_TABLE_NAME IS NOT NULL LIMIT 1);
SET @dropfk = IF(@fkname IS NOT NULL, CONCAT('ALTER TABLE documents DROP FOREIGN KEY `', @fkname, '`'), 'SELECT 1');
PREPARE df FROM @dropfk;
EXECUTE df;
DEALLOCATE PREPARE df;

SET @stmt2 = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'documents' AND COLUMN_NAME = 'status_id') > 0,
  'ALTER TABLE documents DROP COLUMN status_id',
  'SELECT 1'));
PREPARE s2 FROM @stmt2;
EXECUTE s2;
DEALLOCATE PREPARE s2;

ALTER TABLE documents MODIFY COLUMN status VARCHAR(50) NOT NULL;

-- ========== conversions: status ==========
SET @stmt = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'conversions' AND COLUMN_NAME = 'status') > 0,
  'SELECT 1',
  'ALTER TABLE conversions ADD COLUMN status VARCHAR(50) NULL'
));
PREPARE s FROM @stmt;
EXECUTE s;
DEALLOCATE PREPARE s;

SET @has_sid = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'conversions' AND COLUMN_NAME = 'status_id');
SET @upd = IF(@has_sid > 0,
  'UPDATE conversions c INNER JOIN conversion_statuses s ON c.status_id = s.id SET c.status = s.name WHERE c.status IS NULL',
  'SELECT 1');
PREPARE u FROM @upd;
EXECUTE u;
DEALLOCATE PREPARE u;

SET @fkname = (SELECT CONSTRAINT_NAME FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'conversions'
    AND COLUMN_NAME = 'status_id' AND REFERENCED_TABLE_NAME IS NOT NULL LIMIT 1);
SET @dropfk = IF(@fkname IS NOT NULL, CONCAT('ALTER TABLE conversions DROP FOREIGN KEY `', @fkname, '`'), 'SELECT 1');
PREPARE df FROM @dropfk;
EXECUTE df;
DEALLOCATE PREPARE df;

SET @stmt2 = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'conversions' AND COLUMN_NAME = 'status_id') > 0,
  'ALTER TABLE conversions DROP COLUMN status_id',
  'SELECT 1'));
PREPARE s2 FROM @stmt2;
EXECUTE s2;
DEALLOCATE PREPARE s2;

ALTER TABLE conversions MODIFY COLUMN status VARCHAR(50) NOT NULL;

-- ========== cloud_storages: provider ==========
SET @stmt = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'cloud_storages' AND COLUMN_NAME = 'provider') > 0,
  'SELECT 1',
  'ALTER TABLE cloud_storages ADD COLUMN provider VARCHAR(50) NULL'
));
PREPARE s FROM @stmt;
EXECUTE s;
DEALLOCATE PREPARE s;

SET @has_pid = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'cloud_storages' AND COLUMN_NAME = 'provider_id');
SET @upd = IF(@has_pid > 0,
  'UPDATE cloud_storages cs INNER JOIN cloud_providers p ON cs.provider_id = p.id SET cs.provider = p.name WHERE cs.provider IS NULL',
  'SELECT 1');
PREPARE u FROM @upd;
EXECUTE u;
DEALLOCATE PREPARE u;

SET @fkname = (SELECT CONSTRAINT_NAME FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'cloud_storages'
    AND COLUMN_NAME = 'provider_id' AND REFERENCED_TABLE_NAME IS NOT NULL LIMIT 1);
SET @dropfk = IF(@fkname IS NOT NULL, CONCAT('ALTER TABLE cloud_storages DROP FOREIGN KEY `', @fkname, '`'), 'SELECT 1');
PREPARE df FROM @dropfk;
EXECUTE df;
DEALLOCATE PREPARE df;

SET @has_user_idx = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'cloud_storages' AND INDEX_NAME = 'idx_cloud_storages_user_id');
SET @add_user_idx = IF(@has_user_idx > 0, 'SELECT 1', 'ALTER TABLE cloud_storages ADD INDEX idx_cloud_storages_user_id (user_id)');
PREPARE aui FROM @add_user_idx;
EXECUTE aui;
DEALLOCATE PREPARE aui;

SET @has_idx = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'cloud_storages' AND INDEX_NAME = 'unique_user_provider');
SET @dropidx = IF(@has_idx > 0, 'ALTER TABLE cloud_storages DROP INDEX unique_user_provider', 'SELECT 1');
PREPARE di FROM @dropidx;
EXECUTE di;
DEALLOCATE PREPARE di;

SET @stmt2 = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'cloud_storages' AND COLUMN_NAME = 'provider_id') > 0,
  'ALTER TABLE cloud_storages DROP COLUMN provider_id',
  'SELECT 1'));
PREPARE s2 FROM @stmt2;
EXECUTE s2;
DEALLOCATE PREPARE s2;

ALTER TABLE cloud_storages MODIFY COLUMN provider VARCHAR(50) NOT NULL;

SET @has_new_uq = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'cloud_storages' AND INDEX_NAME = 'unique_user_provider');
SET @adduq = IF(@has_new_uq > 0, 'SELECT 1', 'ALTER TABLE cloud_storages ADD UNIQUE KEY unique_user_provider (user_id, provider)');
PREPARE au FROM @adduq;
EXECUTE au;
DEALLOCATE PREPARE au;

-- ========== conversion_settings.quality: INT -> VARCHAR (JPA String) ==========
SET @qt = (SELECT DATA_TYPE FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'conversion_settings' AND COLUMN_NAME = 'quality' LIMIT 1);
SET @qfix = IF(@qt = 'int', 'ALTER TABLE conversion_settings MODIFY COLUMN quality VARCHAR(32) NULL', 'SELECT 1');
PREPARE qf FROM @qfix;
EXECUTE qf;
DEALLOCATE PREPARE qf;
