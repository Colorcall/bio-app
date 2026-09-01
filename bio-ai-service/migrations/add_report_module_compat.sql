-- BioAI report module compatibility fix.
-- Aligns older production databases with the current report repository model
-- and restores the BioAI report menu for roles/packages that already have BioAI access.
-- Safe to run more than once.

CREATE TABLE IF NOT EXISTS `bio_ai_report` (
  `id` varchar(64) NOT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `user_id` bigint DEFAULT NULL,
  `title` varchar(200) NOT NULL,
  `analysis_type` varchar(64) DEFAULT NULL,
  `type` varchar(50) DEFAULT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'pending',
  `output_format` varchar(16) DEFAULT NULL,
  `request_json` text,
  `request_params` text,
  `result_json` text,
  `result_data` text,
  `html_content` longtext,
  `result_html` longtext,
  `file_path` varchar(1024) DEFAULT NULL,
  `error_message` text,
  `processing_time_ms` int DEFAULT NULL,
  `completed_at` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT '',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT '',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_analysis_type` (`analysis_type`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bio-AI 分析报告表';

CREATE TABLE IF NOT EXISTS `bio_ai_report_bak_20260507_reportfix`
AS SELECT * FROM `bio_ai_report`;

SET @type_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bio_ai_report' AND COLUMN_NAME = 'type'
);
SET @type_sql := IF(
  @type_exists > 0,
  'ALTER TABLE `bio_ai_report` MODIFY COLUMN `type` varchar(50) DEFAULT NULL COMMENT ''历史报告类型: species_analysis/survey_report/biodiversity_index''',
  'ALTER TABLE `bio_ai_report` ADD COLUMN `type` varchar(50) DEFAULT NULL COMMENT ''历史报告类型: species_analysis/survey_report/biodiversity_index'' AFTER `analysis_type`'
);
PREPARE type_stmt FROM @type_sql;
EXECUTE type_stmt;
DEALLOCATE PREPARE type_stmt;

SET @analysis_type_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bio_ai_report' AND COLUMN_NAME = 'analysis_type'
);
SET @analysis_type_sql := IF(
  @analysis_type_exists = 0,
  'ALTER TABLE `bio_ai_report` ADD COLUMN `analysis_type` varchar(64) DEFAULT NULL COMMENT ''分析类型'' AFTER `title`',
  'SELECT ''analysis_type column already exists'' AS info'
);
PREPARE analysis_type_stmt FROM @analysis_type_sql;
EXECUTE analysis_type_stmt;
DEALLOCATE PREPARE analysis_type_stmt;

SET @output_format_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bio_ai_report' AND COLUMN_NAME = 'output_format'
);
SET @output_format_sql := IF(
  @output_format_exists = 0,
  'ALTER TABLE `bio_ai_report` ADD COLUMN `output_format` varchar(16) DEFAULT NULL COMMENT ''输出格式: html/markdown/pdf'' AFTER `status`',
  'SELECT ''output_format column already exists'' AS info'
);
PREPARE output_format_stmt FROM @output_format_sql;
EXECUTE output_format_stmt;
DEALLOCATE PREPARE output_format_stmt;

SET @request_json_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bio_ai_report' AND COLUMN_NAME = 'request_json'
);
SET @request_json_sql := IF(
  @request_json_exists = 0,
  'ALTER TABLE `bio_ai_report` ADD COLUMN `request_json` text COMMENT ''请求参数(JSON)'' AFTER `output_format`',
  'SELECT ''request_json column already exists'' AS info'
);
PREPARE request_json_stmt FROM @request_json_sql;
EXECUTE request_json_stmt;
DEALLOCATE PREPARE request_json_stmt;

SET @request_params_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bio_ai_report' AND COLUMN_NAME = 'request_params'
);
SET @request_params_sql := IF(
  @request_params_exists = 0,
  'ALTER TABLE `bio_ai_report` ADD COLUMN `request_params` text COMMENT ''历史请求参数(JSON)'' AFTER `request_json`',
  'SELECT ''request_params column already exists'' AS info'
);
PREPARE request_params_stmt FROM @request_params_sql;
EXECUTE request_params_stmt;
DEALLOCATE PREPARE request_params_stmt;

SET @result_json_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bio_ai_report' AND COLUMN_NAME = 'result_json'
);
SET @result_json_sql := IF(
  @result_json_exists = 0,
  'ALTER TABLE `bio_ai_report` ADD COLUMN `result_json` text COMMENT ''结构化结果数据(JSON)'' AFTER `request_json`',
  'SELECT ''result_json column already exists'' AS info'
);
PREPARE result_json_stmt FROM @result_json_sql;
EXECUTE result_json_stmt;
DEALLOCATE PREPARE result_json_stmt;

SET @result_data_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bio_ai_report' AND COLUMN_NAME = 'result_data'
);
SET @result_data_sql := IF(
  @result_data_exists = 0,
  'ALTER TABLE `bio_ai_report` ADD COLUMN `result_data` text COMMENT ''历史结构化结果数据(JSON)'' AFTER `result_json`',
  'SELECT ''result_data column already exists'' AS info'
);
PREPARE result_data_stmt FROM @result_data_sql;
EXECUTE result_data_stmt;
DEALLOCATE PREPARE result_data_stmt;

SET @html_content_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bio_ai_report' AND COLUMN_NAME = 'html_content'
);
SET @html_content_sql := IF(
  @html_content_exists = 0,
  'ALTER TABLE `bio_ai_report` ADD COLUMN `html_content` longtext COMMENT ''完整HTML报告'' AFTER `result_json`',
  'SELECT ''html_content column already exists'' AS info'
);
PREPARE html_content_stmt FROM @html_content_sql;
EXECUTE html_content_stmt;
DEALLOCATE PREPARE html_content_stmt;

SET @result_html_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bio_ai_report' AND COLUMN_NAME = 'result_html'
);
SET @result_html_sql := IF(
  @result_html_exists = 0,
  'ALTER TABLE `bio_ai_report` ADD COLUMN `result_html` longtext COMMENT ''历史完整HTML报告'' AFTER `html_content`',
  'SELECT ''result_html column already exists'' AS info'
);
PREPARE result_html_stmt FROM @result_html_sql;
EXECUTE result_html_stmt;
DEALLOCATE PREPARE result_html_stmt;

SET @file_path_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bio_ai_report' AND COLUMN_NAME = 'file_path'
);
SET @file_path_sql := IF(
  @file_path_exists = 0,
  'ALTER TABLE `bio_ai_report` ADD COLUMN `file_path` varchar(1024) DEFAULT NULL COMMENT ''导出文件路径'' AFTER `html_content`',
  'SELECT ''file_path column already exists'' AS info'
);
PREPARE file_path_stmt FROM @file_path_sql;
EXECUTE file_path_stmt;
DEALLOCATE PREPARE file_path_stmt;

UPDATE `bio_ai_report`
SET
  `analysis_type` = COALESCE(`analysis_type`, `type`),
  `request_json` = COALESCE(`request_json`, `request_params`),
  `result_json` = COALESCE(`result_json`, `result_data`),
  `html_content` = COALESCE(`html_content`, `result_html`)
WHERE (`analysis_type` IS NULL AND `type` IS NOT NULL)
   OR (`request_json` IS NULL AND `request_params` IS NOT NULL)
   OR (`result_json` IS NULL AND `result_data` IS NOT NULL)
   OR (`html_content` IS NULL AND `result_html` IS NOT NULL);

SET @report_analysis_type_key_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bio_ai_report' AND INDEX_NAME = 'idx_analysis_type'
);
SET @report_analysis_type_key_sql := IF(
  @report_analysis_type_key_exists = 0,
  'ALTER TABLE `bio_ai_report` ADD KEY `idx_analysis_type` (`analysis_type`)',
  'SELECT ''idx_analysis_type already exists'' AS info'
);
PREPARE report_analysis_type_key_stmt FROM @report_analysis_type_key_sql;
EXECUTE report_analysis_type_key_stmt;
DEALLOCATE PREPARE report_analysis_type_key_stmt;

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5349, '报告生成', '', 1, 4, 5300, 'report', 'ep:document', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5350, '报告列表', '', 2, 1, 5349, 'list', 'ep:files', 'bio-ai/report/index', 'BioAiReportList', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5351, '报告查询', 'bio-ai:report:query', 3, 1, 5350, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5352, '报告生成', 'bio-ai:report:generate', 3, 2, 5350, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5353, '报告删除', 'bio-ai:report:delete', 3, 3, 5350, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5354, '生成报告', '', 2, 2, 5349, 'generate', 'ep:edit', 'bio-ai/report/generate', 'BioAiReportGenerate', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5355, '报告模板', '', 2, 3, 5349, 'templates', 'ep:notebook', 'bio-ai/report/templates', 'BioAiReportTemplates', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5356, '模板查询', 'bio-ai:report-template:query', 3, 1, 5355, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE
  `name` = VALUES(`name`),
  `permission` = VALUES(`permission`),
  `type` = VALUES(`type`),
  `sort` = VALUES(`sort`),
  `parent_id` = VALUES(`parent_id`),
  `path` = VALUES(`path`),
  `icon` = VALUES(`icon`),
  `component` = VALUES(`component`),
  `component_name` = VALUES(`component_name`),
  `status` = VALUES(`status`),
  `visible` = VALUES(`visible`),
  `keep_alive` = VALUES(`keep_alive`),
  `always_show` = VALUES(`always_show`),
  `deleted` = VALUES(`deleted`),
  `update_time` = NOW();

CREATE TEMPORARY TABLE IF NOT EXISTS `tmp_bio_ai_report_menu_ids` (`menu_id` bigint NOT NULL PRIMARY KEY);
DELETE FROM `tmp_bio_ai_report_menu_ids`;
INSERT INTO `tmp_bio_ai_report_menu_ids` (`menu_id`) VALUES
(5349), (5350), (5351), (5352), (5353), (5354), (5355), (5356);

INSERT INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT DISTINCT bio_roles.`role_id`, mids.`menu_id`, '1', NOW(), '1', NOW(), 0, bio_roles.`tenant_id`
FROM (
  SELECT DISTINCT `role_id`, `tenant_id`
  FROM `system_role_menu`
  WHERE `deleted` = b'0' AND `menu_id` = 5300
) bio_roles
CROSS JOIN `tmp_bio_ai_report_menu_ids` mids
WHERE NOT EXISTS (
  SELECT 1
  FROM `system_role_menu` existing
  WHERE existing.`deleted` = b'0'
    AND existing.`role_id` = bio_roles.`role_id`
    AND existing.`tenant_id` = bio_roles.`tenant_id`
    AND existing.`menu_id` = mids.`menu_id`
);

UPDATE `system_tenant_package`
SET `menu_ids` = JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 5349), `update_time` = NOW()
WHERE `deleted` = b'0' AND JSON_VALID(`menu_ids`)
  AND JSON_CONTAINS(`menu_ids`, CAST('5300' AS JSON), '$')
  AND NOT JSON_CONTAINS(`menu_ids`, CAST('5349' AS JSON), '$');
UPDATE `system_tenant_package`
SET `menu_ids` = JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 5350), `update_time` = NOW()
WHERE `deleted` = b'0' AND JSON_VALID(`menu_ids`)
  AND JSON_CONTAINS(`menu_ids`, CAST('5300' AS JSON), '$')
  AND NOT JSON_CONTAINS(`menu_ids`, CAST('5350' AS JSON), '$');
UPDATE `system_tenant_package`
SET `menu_ids` = JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 5351), `update_time` = NOW()
WHERE `deleted` = b'0' AND JSON_VALID(`menu_ids`)
  AND JSON_CONTAINS(`menu_ids`, CAST('5300' AS JSON), '$')
  AND NOT JSON_CONTAINS(`menu_ids`, CAST('5351' AS JSON), '$');
UPDATE `system_tenant_package`
SET `menu_ids` = JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 5352), `update_time` = NOW()
WHERE `deleted` = b'0' AND JSON_VALID(`menu_ids`)
  AND JSON_CONTAINS(`menu_ids`, CAST('5300' AS JSON), '$')
  AND NOT JSON_CONTAINS(`menu_ids`, CAST('5352' AS JSON), '$');
UPDATE `system_tenant_package`
SET `menu_ids` = JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 5353), `update_time` = NOW()
WHERE `deleted` = b'0' AND JSON_VALID(`menu_ids`)
  AND JSON_CONTAINS(`menu_ids`, CAST('5300' AS JSON), '$')
  AND NOT JSON_CONTAINS(`menu_ids`, CAST('5353' AS JSON), '$');
UPDATE `system_tenant_package`
SET `menu_ids` = JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 5354), `update_time` = NOW()
WHERE `deleted` = b'0' AND JSON_VALID(`menu_ids`)
  AND JSON_CONTAINS(`menu_ids`, CAST('5300' AS JSON), '$')
  AND NOT JSON_CONTAINS(`menu_ids`, CAST('5354' AS JSON), '$');
UPDATE `system_tenant_package`
SET `menu_ids` = JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 5355), `update_time` = NOW()
WHERE `deleted` = b'0' AND JSON_VALID(`menu_ids`)
  AND JSON_CONTAINS(`menu_ids`, CAST('5300' AS JSON), '$')
  AND NOT JSON_CONTAINS(`menu_ids`, CAST('5355' AS JSON), '$');
UPDATE `system_tenant_package`
SET `menu_ids` = JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 5356), `update_time` = NOW()
WHERE `deleted` = b'0' AND JSON_VALID(`menu_ids`)
  AND JSON_CONTAINS(`menu_ids`, CAST('5300' AS JSON), '$')
  AND NOT JSON_CONTAINS(`menu_ids`, CAST('5356' AS JSON), '$');
