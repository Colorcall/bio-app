-- ============================================================
-- Phase 5: Wiki Usage Log
-- Tracks every wiki context retrieval so we can measure hit rate,
-- top pages, empty-context rate, and per-feature usage.
-- ============================================================

CREATE TABLE IF NOT EXISTS `bio_ai_wiki_usage_log` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id`   BIGINT        NOT NULL COMMENT '租户ID',
  `feature`     VARCHAR(32)   NOT NULL COMMENT '使用场景: chat|analysis|report|search',
  `query`       VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '查询文本（截断到1024）',
  `page_ids`    VARCHAR(512)  DEFAULT NULL COMMENT '命中的页面ID逗号分隔，空表示 miss',
  `page_count`  INT           NOT NULL DEFAULT 0 COMMENT '命中页面数',
  `top_score`   DECIMAL(6,4)  DEFAULT NULL COMMENT '最高相关度分数',
  `match_type`  VARCHAR(16)   DEFAULT NULL COMMENT 'vector|keyword|hybrid',
  `user_id`     BIGINT        DEFAULT NULL COMMENT '操作用户ID',
  `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_wul_tenant_time` (`tenant_id`, `create_time`),
  KEY `idx_wul_tenant_feature` (`tenant_id`, `feature`),
  KEY `idx_wul_tenant_pages` (`tenant_id`, `page_ids`(64))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Wiki使用日志(Phase 5)';
