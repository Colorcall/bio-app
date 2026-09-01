SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `plant_quadrat_species`;
CREATE TABLE `plant_quadrat_species` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `quadrat_id` bigint NOT NULL COMMENT '样方编号',
  `type` tinyint NOT NULL COMMENT '类型：1-乔木，2-灌木，3-草本',
  `plant_id` int DEFAULT NULL COMMENT '植物ID',
  `plant_name_cn` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '中文名',
  `plant_name_lat` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '拉丁名',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_quadrat_type_plant` (`tenant_id`, `quadrat_id`, `type`, `plant_id`),
  KEY `idx_quadrat_id` (`quadrat_id`),
  KEY `idx_type` (`type`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='植物样方物种清单（基线名录）';

SET FOREIGN_KEY_CHECKS = 1;
