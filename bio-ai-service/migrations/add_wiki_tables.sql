-- Migration: Add wiki module tables (Phase 1)
-- Date: 2026-04-16

-- ============================================================
-- 1. Wiki Pages
-- ============================================================
CREATE TABLE IF NOT EXISTS `bio_ai_wiki_page` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id`         BIGINT       NOT NULL COMMENT '租户ID',
  `slug`              VARCHAR(512) NOT NULL COMMENT 'URL友好的唯一标识（租户内唯一）',
  `title`             VARCHAR(512) NOT NULL COMMENT '页面标题',
  `content`           TEXT         DEFAULT NULL COMMENT 'Markdown正文',
  `summary`           TEXT         DEFAULT NULL COMMENT 'AI生成的摘要',
  `category`          VARCHAR(64)  DEFAULT NULL COMMENT '分类: species|habitat|policy|research|concept',
  `tags_json`         TEXT         DEFAULT NULL COMMENT '标签JSON数组',
  `frontmatter_json`  TEXT         DEFAULT NULL COMMENT 'YAML式元数据JSON',
  `source_type`       VARCHAR(64)  DEFAULT NULL COMMENT '来源类型: document|analysis|manual|url',
  `source_id`         VARCHAR(36)  DEFAULT NULL COMMENT '来源ID（知识库文档或分析结果）',
  `quality_score`     INT          DEFAULT NULL COMMENT '质量分 0-100',
  `view_count`        INT          NOT NULL DEFAULT 0 COMMENT '浏览次数',
  `version`           INT          NOT NULL DEFAULT 1 COMMENT '版本号',
  `status`            VARCHAR(16)  NOT NULL DEFAULT 'active' COMMENT '状态: active|stale|archived',
  `created_by`        BIGINT       DEFAULT NULL COMMENT '创建者用户ID',
  `last_refreshed_at` DATETIME     DEFAULT NULL COMMENT '最近AI刷新时间',
  `create_time`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`       DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`           SMALLINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除 0=正常 1=删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_wiki_page_tenant_slug` (`tenant_id`, `slug`),
  KEY `idx_wiki_page_tenant_category` (`tenant_id`, `category`),
  KEY `idx_wiki_page_tenant_status` (`tenant_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Wiki知识页面表';

-- ============================================================
-- 2. Wiki Links (page-to-page relationships)
-- ============================================================
CREATE TABLE IF NOT EXISTS `bio_ai_wiki_link` (
  `id`             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id`      BIGINT      NOT NULL COMMENT '租户ID',
  `from_page_id`   BIGINT      NOT NULL COMMENT '源页面ID',
  `to_page_id`     BIGINT      NOT NULL COMMENT '目标页面ID',
  `relation_type`  VARCHAR(64) NOT NULL DEFAULT 'related' COMMENT '关系类型: related|parent|see_also|contradicts',
  `confidence`     FLOAT       DEFAULT NULL COMMENT 'AI置信度 0.0-1.0',
  `create_time`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    DATETIME    DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`        SMALLINT    NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_wiki_link_pair` (`tenant_id`, `from_page_id`, `to_page_id`),
  KEY `idx_wiki_link_tenant_from` (`tenant_id`, `from_page_id`),
  KEY `idx_wiki_link_tenant_to` (`tenant_id`, `to_page_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Wiki页面关联关系表';

-- ============================================================
-- 3. Wiki Operation Log
-- ============================================================
CREATE TABLE IF NOT EXISTS `bio_ai_wiki_operation_log` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id`   BIGINT      NOT NULL COMMENT '租户ID',
  `page_id`     BIGINT      DEFAULT NULL COMMENT '关联页面ID（批量操作可为空）',
  `operation`   VARCHAR(64) NOT NULL COMMENT '操作类型: ingest|update|delete|lint|refresh|promote',
  `detail`      TEXT        DEFAULT NULL COMMENT '操作详情JSON',
  `operator_id` BIGINT      DEFAULT NULL COMMENT '操作人用户ID',
  `source`      VARCHAR(64) DEFAULT NULL COMMENT '触发来源: api|system|job',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME    DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`     SMALLINT    NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_wiki_oplog_tenant_page` (`tenant_id`, `page_id`),
  KEY `idx_wiki_oplog_tenant_op` (`tenant_id`, `operation`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Wiki操作日志表';
