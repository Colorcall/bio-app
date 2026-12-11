-- 已有审核库升级；历史记录的客户端编号为 NULL，原审核数据保持可读。
SET @app_column_exists = (SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'app_data_submission' AND column_name = 'client_record_id');
SET @app_ddl = IF(@app_column_exists = 0,
  'ALTER TABLE app_data_submission ADD COLUMN client_record_id varchar(64) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL AFTER submission_no',
  'SELECT 1');
PREPARE app_migration FROM @app_ddl;
EXECUTE app_migration;
DEALLOCATE PREPARE app_migration;

SET @app_hash_exists = (SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'app_data_submission' AND column_name = 'client_request_hash');
SET @app_ddl = IF(@app_hash_exists = 0,
  'ALTER TABLE app_data_submission ADD COLUMN client_request_hash char(64) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL AFTER client_record_id',
  'SELECT 1');
PREPARE app_migration FROM @app_ddl;
EXECUTE app_migration;
DEALLOCATE PREPARE app_migration;

SET @app_index_exists = (SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'app_data_submission' AND index_name = 'uk_app_client_record');
SET @app_ddl = IF(@app_index_exists = 0,
  'ALTER TABLE app_data_submission ADD UNIQUE KEY uk_app_client_record (tenant_id, submitter_id, client_record_id)',
  'SELECT 1');
PREPARE app_migration FROM @app_ddl;
EXECUTE app_migration;
DEALLOCATE PREPARE app_migration;
