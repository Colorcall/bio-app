-- BioAI chat fix: keep conversation table aligned with chat_service/db_service.
-- Safe to run more than once.

CREATE TABLE IF NOT EXISTS `bio_ai_conversation_bak_20260507_chatfix`
AS SELECT * FROM `bio_ai_conversation`;

SET @summary_exists := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'bio_ai_conversation'
    AND COLUMN_NAME = 'summary'
);

SET @summary_sql := IF(
  @summary_exists = 0,
  'ALTER TABLE `bio_ai_conversation` ADD COLUMN `summary` TEXT DEFAULT NULL COMMENT ''会话摘要'' AFTER `message_count`',
  'SELECT ''summary column already exists'' AS info'
);

PREPARE summary_stmt FROM @summary_sql;
EXECUTE summary_stmt;
DEALLOCATE PREPARE summary_stmt;
