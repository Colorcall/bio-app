-- 先在业务数据库执行一次，保留已有的提交、审核结果和原始客户端回执。
CREATE TABLE IF NOT EXISTS app_submission_edit_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  submission_id BIGINT NOT NULL,
  editor_id BIGINT NOT NULL,
  editor_name VARCHAR(128) NOT NULL,
  reason VARCHAR(500) DEFAULT NULL,
  changes_json LONGTEXT NOT NULL COMMENT '仅记录修改字段的路径和前后值',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_submission_edit (tenant_id, submission_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='待审核采集数据修改记录';
