-- =====================================================
-- 植物监测模块核心表结构
-- 文件名: sql/plant_monitor/01_core_schema/01_plant_monitor_database_schema.sql
-- 说明: 整合所有植物监测相关的表结构（站点、样方、记录、物种）
-- 创建时间: 2025-12-17
-- =====================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 1. 植物监测站点表 (plant_monitor_site)
-- ----------------------------
DROP TABLE IF EXISTS `plant_monitor_site`;
CREATE TABLE `plant_monitor_site` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '站点编号',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '站点名称',
  `code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '站点编码',
  `type` tinyint DEFAULT NULL COMMENT '监测类型：1-乔木层 2-灌木层 3-草本层',
  `place_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '地点名称',
  `place_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '样地编号',
  `area` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '所属区域',
  `longitude` decimal(10,6) DEFAULT NULL COMMENT '经度',
  `latitude` decimal(10,6) DEFAULT NULL COMMENT '纬度',
  `altitude` decimal(10,2) DEFAULT NULL COMMENT '海拔(米)',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '站点描述',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_name` (`name`),
  KEY `idx_code` (`code`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='植物监测站点表';

-- ----------------------------
-- 2. 植物监测样方表 (plant_quadrat)
-- ----------------------------
DROP TABLE IF EXISTS `plant_quadrat`;
CREATE TABLE `plant_quadrat` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '样方编号',
  `site_id` bigint NOT NULL COMMENT '所属站点ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '样方名称',
  `code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '样方编码',
  `type` tinyint NOT NULL DEFAULT '1' COMMENT '样方类型：1-乔木，2-灌木，3-草本',
  `length` decimal(10,2) DEFAULT NULL COMMENT '样方长度(米)',
  `width` decimal(10,2) DEFAULT NULL COMMENT '样方宽度(米)',
  `area` decimal(10,2) DEFAULT NULL COMMENT '样方面积(平方米)',
  `longitude` decimal(10,6) DEFAULT NULL COMMENT '经度',
  `latitude` decimal(10,6) DEFAULT NULL COMMENT '纬度',
  `altitude` decimal(10,2) DEFAULT NULL COMMENT '海拔(米)',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '样方描述',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_site_id` (`site_id`),
  KEY `idx_name` (`name`),
  KEY `idx_code` (`code`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='植物监测样方表';

-- ----------------------------
-- 3. 植物监测记录表 (plant_monitor_record)
-- ----------------------------
DROP TABLE IF EXISTS `plant_monitor_record`;
CREATE TABLE `plant_monitor_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `site_id` bigint DEFAULT NULL COMMENT '监测点位ID',
  `quadrat_id` bigint DEFAULT NULL COMMENT '样方ID',
  `type` tinyint NOT NULL DEFAULT '1' COMMENT '监测类型：1-乔木，2-灌木，3-草本',
  `place_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '地点名称',
  `place_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '样地编号',
  `quadrat_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '样方编号',
  `quadrat_size` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '样方大小',
  `plot_area` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '样地面积',
  `longitude` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '经度(原始文本)',
  `latitude` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '纬度(原始文本)',
  `altitude` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '海拔(原始文本)',
  `monitor_time` datetime DEFAULT NULL COMMENT '监测时间',
  `weather` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '天气情况',
  `monitor_user` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '监测人员（逗号分隔）',
  `sample_photo` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '样本照片路径',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `deleted_time` datetime DEFAULT NULL COMMENT '删除时间',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
  `monitor_data` json DEFAULT NULL COMMENT '监测数据JSON(包含基础信息和物种数据)',
  PRIMARY KEY (`id`),
  KEY `idx_site_id` (`site_id`),
  KEY `idx_quadrat_id` (`quadrat_id`),
  KEY `idx_monitor_time` (`monitor_time`),
  KEY `idx_tenant_id_deleted` (`tenant_id`,`deleted`),
  KEY `idx_quadrat_time` (`quadrat_id`,`monitor_time`),
  KEY `idx_type_time` (`type`,`monitor_time`),
  KEY `idx_tenant_place_name` (`tenant_id`,`place_name`),
  KEY `idx_tenant_place_code` (`tenant_id`,`place_code`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='植物监测记录表';

-- ----------------------------
-- 4. 乔木层监测物种表 (plant_monitor_species_tree)
-- ----------------------------
DROP TABLE IF EXISTS `plant_monitor_species_tree`;
CREATE TABLE `plant_monitor_species_tree` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `record_id` bigint NOT NULL COMMENT '监测记录ID',
  `plant_id` int DEFAULT NULL COMMENT '植物ID',
  `plant_name_cn` varchar(100) DEFAULT NULL COMMENT '中文名',
  `plant_name_lat` varchar(100) DEFAULT NULL COMMENT '拉丁名',
  `count` int DEFAULT NULL COMMENT '株数',
  `dbh` decimal(10,2) DEFAULT NULL COMMENT '胸径(cm)',
  `height` decimal(10,2) DEFAULT NULL COMMENT '高度(m)',
  `branch_height` decimal(10,2) DEFAULT NULL COMMENT '枝下高(m)',
  `crown_length` decimal(10,2) DEFAULT NULL COMMENT '冠幅长(cm)',
  `crown_width` decimal(10,2) DEFAULT NULL COMMENT '冠幅宽(cm)',
  `phenology` varchar(100) DEFAULT NULL COMMENT '物候期',
  `photo_name` varchar(500) DEFAULT NULL COMMENT '照片文件名',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) DEFAULT '',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT '',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint(1) NOT NULL DEFAULT '0',
  `tenant_id` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_record_id` (`record_id`),
  KEY `idx_tenant_deleted` (`tenant_id`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='乔木层监测物种';

-- ----------------------------
-- 5. 灌木层监测物种表 (plant_monitor_species_shrub)
-- ----------------------------
DROP TABLE IF EXISTS `plant_monitor_species_shrub`;
CREATE TABLE `plant_monitor_species_shrub` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `record_id` bigint NOT NULL COMMENT '监测记录ID',
  `plant_id` int DEFAULT NULL COMMENT '植物ID',
  `plant_name_cn` varchar(100) DEFAULT NULL COMMENT '中文名',
  `plant_name_lat` varchar(100) DEFAULT NULL COMMENT '拉丁名',
  `cluster_count` int DEFAULT NULL COMMENT '株丛数',
  `max_base_diameter` decimal(10,2) DEFAULT NULL COMMENT '最大基径(cm)',
  `avg_base_diameter` decimal(10,2) DEFAULT NULL COMMENT '平均基径(cm)',
  `coverage` decimal(10,2) DEFAULT NULL COMMENT '盖度(%)',
  `max_height` decimal(10,2) DEFAULT NULL COMMENT '最大高度(m)',
  `avg_height` decimal(10,2) DEFAULT NULL COMMENT '平均高度(m)',
  `phenology` varchar(100) DEFAULT NULL COMMENT '物候期',
  `photo_name` varchar(500) DEFAULT NULL COMMENT '照片文件名',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) DEFAULT '',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT '',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint(1) NOT NULL DEFAULT '0',
  `tenant_id` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_record_id` (`record_id`),
  KEY `idx_tenant_deleted` (`tenant_id`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='灌木层监测物种';

-- ----------------------------
-- 6. 草本层监测物种表 (plant_monitor_species_herb)
-- ----------------------------
DROP TABLE IF EXISTS `plant_monitor_species_herb`;
CREATE TABLE `plant_monitor_species_herb` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `record_id` bigint NOT NULL COMMENT '监测记录ID',
  `plant_id` int DEFAULT NULL COMMENT '植物ID',
  `plant_name_cn` varchar(100) DEFAULT NULL COMMENT '中文名',
  `plant_name_lat` varchar(100) DEFAULT NULL COMMENT '拉丁名',
  `density` decimal(10,2) DEFAULT NULL COMMENT '密度(株/㎡)',
  `coverage` decimal(10,2) DEFAULT NULL COMMENT '盖度(%)',
  `abundance` decimal(10,2) DEFAULT NULL COMMENT '多度(%)',
  `max_height` decimal(10,2) DEFAULT NULL COMMENT '最大高度(m)',
  `avg_height` decimal(10,2) DEFAULT NULL COMMENT '平均高度(m)',
  `phenology` varchar(100) DEFAULT NULL COMMENT '物候期',
  `photo_name` varchar(500) DEFAULT NULL COMMENT '照片文件名',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) DEFAULT '',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT '',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint(1) NOT NULL DEFAULT '0',
  `tenant_id` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_record_id` (`record_id`),
  KEY `idx_tenant_deleted` (`tenant_id`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='草本层监测物种';

SET FOREIGN_KEY_CHECKS = 1;

-- 插入默认数据（实验林场）
INSERT INTO `plant_monitor_site` (`id`, `name`, `code`, `place_name`, `place_code`, `area`, `longitude`, `latitude`, `altitude`, `description`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) 
VALUES 
(1, '东北林业大学实验林场', 'SITE-001', '东北林业大学实验林场', 'STUDY-SITE-001', '黑龙江省哈尔滨市', 126.647000, 45.757000, 150.50, '用于长期生态监测', 0, '1', NOW(), '1', NOW(), 0, 1)
ON DUPLICATE KEY UPDATE name=name;

INSERT INTO `plant_quadrat` (`id`, `site_id`, `name`, `code`, `type`, `length`, `width`, `area`, `longitude`, `latitude`, `altitude`, `description`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) 
VALUES 
(1, 1, '乔木样方1', 'QUAD001', 1, 20.00, 20.00, 400.00, 126.647000, 45.757000, 150.50, '20x20米乔木样方', 0, '1', NOW(), '1', NOW(), 0, 1)
ON DUPLICATE KEY UPDATE name=name;

SELECT '✅ 植物监测模块核心表结构创建完成' as message;
