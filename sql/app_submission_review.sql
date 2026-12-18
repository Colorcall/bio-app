-- App 采集数据统一审核池（MySQL）
-- 执行后，App 新增数据先进入本表；管理端审核通过后再写入原业务表。

CREATE TABLE IF NOT EXISTS `app_data_submission` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `submission_no` varchar(40) NOT NULL COMMENT '提交编号',
  `client_record_id` varchar(64) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT '客户端提交编号',
  `client_request_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT '首次提交内容摘要',
  `module_type` varchar(40) NOT NULL COMMENT '业务类型',
  `biz_title` varchar(200) NOT NULL COMMENT '数据标题',
  `biz_summary` varchar(500) DEFAULT NULL COMMENT '摘要',
  `payload` longtext NOT NULL COMMENT '原始业务 JSON',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0待审核 1通过 2驳回 3处理中',
  `submitter_id` bigint DEFAULT NULL COMMENT '提交人',
  `submitter_name` varchar(100) DEFAULT NULL COMMENT '提交人名称',
  `submit_time` datetime NOT NULL COMMENT '提交时间',
  `reviewer_id` bigint DEFAULT NULL COMMENT '审核人',
  `reviewer_name` varchar(100) DEFAULT NULL COMMENT '审核人名称',
  `review_time` datetime DEFAULT NULL COMMENT '审核时间',
  `review_comment` varchar(500) DEFAULT NULL COMMENT '审核意见/驳回原因',
  `biz_id` bigint DEFAULT NULL COMMENT '审核通过后的业务主键',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_submission_no` (`tenant_id`, `submission_no`),
  UNIQUE KEY `uk_app_client_record` (`tenant_id`, `submitter_id`, `client_record_id`),
  KEY `idx_tenant_status_time` (`tenant_id`, `status`, `submit_time`),
  KEY `idx_tenant_submitter` (`tenant_id`, `submitter_id`, `submit_time`),
  KEY `idx_module_type` (`module_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='App 采集数据审核池';

-- 业务模块菜单固定使用 5000-6999 区间。将自增起点至少提升到 7000，
-- 避免本脚本先于其它模块执行时占用它们预留的菜单 ID。
ALTER TABLE `system_menu` AUTO_INCREMENT = 7000;

-- 管理端菜单使用自增主键，不占用业务模块固定 ID，避免覆盖已有菜单。
-- 如果此前已经执行过本脚本，则按路径/权限/名称复用原记录，因此可重复执行。
SET @app_root_menu_id := (
  SELECT `id` FROM `system_menu`
  WHERE `parent_id` = 0 AND `path` = '/app'
  ORDER BY `id` LIMIT 1
);

INSERT INTO `system_menu`
(`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 'App 管理', '', 1, 90, 0, '/app', 'ep:cellphone', NULL, NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0
WHERE @app_root_menu_id IS NULL;

SET @app_root_menu_id := COALESCE(@app_root_menu_id, LAST_INSERT_ID());

SET @app_review_menu_id := (
  SELECT `id` FROM `system_menu`
  WHERE `type` = 2 AND `permission` = 'app:submission:review'
  ORDER BY `id` LIMIT 1
);

INSERT INTO `system_menu`
(`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '数据审核', 'app:submission:review', 2, 1, @app_root_menu_id, 'submission', 'ep:stamp', 'app/submission/index', 'AppSubmissionReview', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0
WHERE @app_review_menu_id IS NULL;

SET @app_review_menu_id := COALESCE(@app_review_menu_id, LAST_INSERT_ID());

-- 已有审核菜单恢复为当前代码要求的路由配置。
UPDATE `system_menu`
SET `name` = '数据审核', `parent_id` = @app_root_menu_id, `path` = 'submission',
    `icon` = 'ep:stamp', `component` = 'app/submission/index',
    `component_name` = 'AppSubmissionReview', `status` = 0, `visible` = 1,
    `deleted` = 0, `updater` = '1', `update_time` = NOW()
WHERE `id` = @app_review_menu_id;

SET @app_query_menu_id := (
  SELECT `id` FROM `system_menu`
  WHERE `type` = 3 AND `name` = 'App 数据查询'
    AND `permission` = 'app:submission:review'
  ORDER BY `id` LIMIT 1
);

INSERT INTO `system_menu`
(`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 'App 数据查询', 'app:submission:review', 3, 1, @app_review_menu_id, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0
WHERE @app_query_menu_id IS NULL;

SET @app_query_menu_id := COALESCE(@app_query_menu_id, LAST_INSERT_ID());

SET @app_review_action_menu_id := (
  SELECT `id` FROM `system_menu`
  WHERE `type` = 3 AND `name` = 'App 数据审核操作'
    AND `permission` = 'app:submission:review'
  ORDER BY `id` LIMIT 1
);

INSERT INTO `system_menu`
(`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 'App 数据审核操作', 'app:submission:review', 3, 2, @app_review_menu_id, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0
WHERE @app_review_action_menu_id IS NULL;

SET @app_review_action_menu_id := COALESCE(@app_review_action_menu_id, LAST_INSERT_ID());

UPDATE `system_menu`
SET `parent_id` = @app_review_menu_id, `status` = 0, `deleted` = 0,
    `updater` = '1', `update_time` = NOW()
WHERE `id` IN (@app_query_menu_id, @app_review_action_menu_id);

-- 默认授权给租户 1 的角色 1（若该角色存在）。其他角色/租户请在“系统管理 → 角色管理”中授权。
-- system_role_menu 没有 (role_id, menu_id, tenant_id) 唯一约束，因此显式去重。
UPDATE `system_role_menu`
SET `deleted` = 0, `updater` = '1', `update_time` = NOW()
WHERE `role_id` = 1 AND `tenant_id` = 1
  AND `menu_id` IN (@app_root_menu_id, @app_review_menu_id, @app_query_menu_id, @app_review_action_menu_id);

INSERT INTO `system_role_menu`
(`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT 1, menu_ids.menu_id, '1', NOW(), '1', NOW(), 0, 1
FROM (
  SELECT @app_root_menu_id AS menu_id UNION ALL
  SELECT @app_review_menu_id UNION ALL
  SELECT @app_query_menu_id UNION ALL
  SELECT @app_review_action_menu_id
) AS menu_ids
WHERE EXISTS (
  SELECT 1 FROM `system_role` role_record
  WHERE role_record.`id` = 1 AND role_record.`tenant_id` = 1 AND role_record.`deleted` = 0
)
AND NOT EXISTS (
  SELECT 1 FROM `system_role_menu` existing
  WHERE existing.`role_id` = 1
    AND existing.`menu_id` = menu_ids.menu_id
    AND existing.`tenant_id` = 1
);

-- 执行结果检查：应返回 4 行，分别为目录、审核页面和两个权限按钮。
SELECT `id`, `name`, `permission`, `type`, `parent_id`, `path`, `component`, `deleted`
FROM `system_menu`
WHERE `id` IN (@app_root_menu_id, @app_review_menu_id, @app_query_menu_id, @app_review_action_menu_id)
ORDER BY `type`, `sort`;
