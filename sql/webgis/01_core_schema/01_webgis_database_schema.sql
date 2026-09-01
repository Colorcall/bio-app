-- =====================================================
-- WebGIS模块数据库表结构
-- 文件名: sql/webgis/01_core_schema/01_webgis_database_schema.sql
-- 说明: 创建WebGIS模块的核心表（地图设置、图层、数据源）
-- 创建时间: 2025-12-17
-- =====================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ================= 地图设置表 =================
CREATE TABLE IF NOT EXISTS `webgis_map_setting` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `center_longitude` double NOT NULL,
  `center_latitude` double NOT NULL,
  `zoom_level` int NOT NULL,
  `basemap_type` varchar(50) NOT NULL,
  `engine_type` varchar(50) NOT NULL DEFAULT 'arcgis' COMMENT '地图引擎类型（arcgis、geoserver-leaflet 等）',
  `is_default` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否默认',
  `enabled` bit(1) NOT NULL DEFAULT b'1',
  `remark` varchar(500) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `creator` varchar(64) DEFAULT '',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT '',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='地图设置表';

-- ================= 图层管理表 =================
CREATE TABLE IF NOT EXISTS `webgis_layer` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `type` varchar(50) NOT NULL,
  `provider_type` varchar(50) DEFAULT NULL COMMENT '提供方类型（arcgis、geoserver等）',
  `service_type` varchar(50) DEFAULT NULL COMMENT '服务类型（wms、wfs、wmts等）',
  `workspace` varchar(100) DEFAULT NULL COMMENT 'GeoServer 工作空间',
  `layer_name` varchar(200) DEFAULT NULL COMMENT 'GeoServer 图层名称',
  `url` varchar(1000) DEFAULT NULL,
  `order` int NOT NULL DEFAULT 0,
  `visible` bit(1) NOT NULL DEFAULT b'1',
  `config` text,
  `datasource_id` bigint DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `creator` varchar(64) DEFAULT '',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT '',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图层管理表';

-- ================= 数据源管理表 =================
CREATE TABLE IF NOT EXISTS `webgis_datasource` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `type` varchar(50) NOT NULL,
  `url` varchar(500) NOT NULL,
  `username` varchar(100) DEFAULT NULL,
  `password` varchar(100) DEFAULT NULL,
  `config` text,
  `enabled` bit(1) NOT NULL DEFAULT b'1',
  `test_query` varchar(255) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `creator` varchar(64) DEFAULT '',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` varchar(64) DEFAULT '',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` bit(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='WebGIS数据源表';

-- ================= 设置默认地图配置 =================
-- 确保至少有一个默认地图配置
SET @cnt := (SELECT COUNT(*) FROM webgis_map_setting WHERE is_default=1);
SET @sql := IF(@cnt=0,'UPDATE webgis_map_setting SET is_default=1 WHERE enabled=1 ORDER BY id LIMIT 1','SELECT "default present"');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET FOREIGN_KEY_CHECKS = 1;

SELECT '✅ WebGIS模块表结构创建完成' as message;
