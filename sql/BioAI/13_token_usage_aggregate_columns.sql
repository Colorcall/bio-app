-- BioAI token usage compatibility fix.
-- Adds aggregation columns expected by app.core.token_budget to older token usage tables.
-- Safe to run more than once.

CREATE TABLE IF NOT EXISTS `bio_ai_token_usage` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint NOT NULL,
  `date` date NOT NULL,
  `user_id` bigint DEFAULT NULL,
  `model` varchar(128) NOT NULL DEFAULT 'unknown',
  `prompt_tokens` bigint NOT NULL DEFAULT 0,
  `completion_tokens` bigint NOT NULL DEFAULT 0,
  `request_count` int NOT NULL DEFAULT 0,
  `total_tokens` bigint NOT NULL DEFAULT 0,
  `request_type` varchar(64) DEFAULT 'chat',
  `conversation_id` varchar(64) DEFAULT NULL,
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_date_model` (`tenant_id`, `date`, `model`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BioAI Token用量统计';

SET @date_exists := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'bio_ai_token_usage'
    AND COLUMN_NAME = 'date'
);

SET @date_sql := IF(
  @date_exists = 0,
  'ALTER TABLE `bio_ai_token_usage` ADD COLUMN `date` DATE NULL AFTER `tenant_id`',
  'SELECT ''date column already exists'' AS info'
);

PREPARE date_stmt FROM @date_sql;
EXECUTE date_stmt;
DEALLOCATE PREPARE date_stmt;

UPDATE `bio_ai_token_usage`
SET `date` = DATE(COALESCE(`create_time`, NOW()))
WHERE `date` IS NULL;

SET @date_nullable := (
  SELECT IS_NULLABLE
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'bio_ai_token_usage'
    AND COLUMN_NAME = 'date'
);

SET @date_not_null_sql := IF(
  @date_nullable = 'YES',
  'ALTER TABLE `bio_ai_token_usage` MODIFY COLUMN `date` DATE NOT NULL',
  'SELECT ''date column already not null'' AS info'
);

PREPARE date_not_null_stmt FROM @date_not_null_sql;
EXECUTE date_not_null_stmt;
DEALLOCATE PREPARE date_not_null_stmt;

SET @request_count_exists := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'bio_ai_token_usage'
    AND COLUMN_NAME = 'request_count'
);

SET @request_count_sql := IF(
  @request_count_exists = 0,
  'ALTER TABLE `bio_ai_token_usage` ADD COLUMN `request_count` INT NOT NULL DEFAULT 1 AFTER `completion_tokens`',
  'SELECT ''request_count column already exists'' AS info'
);

PREPARE request_count_stmt FROM @request_count_sql;
EXECUTE request_count_stmt;
DEALLOCATE PREPARE request_count_stmt;

SET @token_usage_key_exists := (
  SELECT COUNT(*)
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'bio_ai_token_usage'
    AND INDEX_NAME = 'uk_tenant_date_model'
);

SET @token_usage_key_sql := IF(
  @token_usage_key_exists = 0,
  'ALTER TABLE `bio_ai_token_usage` ADD UNIQUE KEY `uk_tenant_date_model` (`tenant_id`, `date`, `model`)',
  'SELECT ''uk_tenant_date_model already exists'' AS info'
);

PREPARE token_usage_key_stmt FROM @token_usage_key_sql;
EXECUTE token_usage_key_stmt;
DEALLOCATE PREPARE token_usage_key_stmt;
