-- 生物分类信息表
CREATE TABLE IF NOT EXISTS `bio_classification` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `parent_id` bigint NOT NULL DEFAULT '0' COMMENT '父分类ID',
  `name` varchar(100) NOT NULL COMMENT '分类名称',
  `type` varchar(50) DEFAULT NULL COMMENT '分类类型，用于区分植物、动物等大类',
  `phylum` varchar(100) DEFAULT NULL COMMENT '门',
  `clazz` varchar(100) DEFAULT NULL COMMENT '纲',
  `order` varchar(100) DEFAULT NULL COMMENT '目',
  `family` varchar(100) DEFAULT NULL COMMENT '科',
  `genus` varchar(100) DEFAULT NULL COMMENT '属',
  `latin` varchar(255) DEFAULT NULL COMMENT '拉丁名',
  `sort` int DEFAULT '0' COMMENT '排序字段',
  `status` tinyint DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_name` (`name`),
  KEY `idx_type` (`type`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='生物分类信息表';

-- 初始化分类根节点数据（可选）
-- INSERT INTO `bio_classification` (`id`, `parent_id`, `name`, `type`, `status`, `tenant_id`)
-- VALUES (100, 0, '生物分类', NULL, 0, 1);
