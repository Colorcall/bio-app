-- Migration: Add bio_ai_analysis_result table
-- Date: 2026-03-08

CREATE TABLE IF NOT EXISTS `bio_ai_analysis_result` (
  `id` VARCHAR(36) NOT NULL COMMENT 'UUID主键',
  `tenant_id` BIGINT NOT NULL COMMENT '租户ID',
  `user_id` BIGINT DEFAULT NULL COMMENT '用户ID',
  `datasource_id` VARCHAR(64) DEFAULT NULL COMMENT '数据源ID',
  `question` TEXT NOT NULL COMMENT '原始问题',
  `title` VARCHAR(256) DEFAULT NULL COMMENT '显示标题',
  `sql_text` TEXT DEFAULT NULL COMMENT '执行的SQL',
  `data_json` TEXT DEFAULT NULL COMMENT '查询结果DataResult',
  `viz_json` TEXT DEFAULT NULL COMMENT '可视化规格VizSpec',
  `semantic_json` TEXT DEFAULT NULL COMMENT '语义分析结果',
  `sql_plan_json` TEXT DEFAULT NULL COMMENT 'SQL计划详情',
  `insights_json` TEXT DEFAULT NULL COMMENT '洞察列表',
  `followups_json` TEXT DEFAULT NULL COMMENT '推荐追问',
  `report_draft` TEXT DEFAULT NULL COMMENT 'Markdown报告草稿',
  `skill_name` VARCHAR(128) DEFAULT NULL COMMENT '使用的技能',
  `row_count` INT DEFAULT NULL COMMENT '结果行数',
  `latency_ms` INT DEFAULT NULL COMMENT '延迟(ms)',
  `model_name` VARCHAR(64) DEFAULT NULL COMMENT 'LLM模型',
  `status` VARCHAR(16) NOT NULL DEFAULT 'completed' COMMENT '状态',
  `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
  `deleted` SMALLINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_user` (`tenant_id`, `user_id`),
  KEY `idx_tenant_datasource` (`tenant_id`, `datasource_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BI分析结果持久化表';
