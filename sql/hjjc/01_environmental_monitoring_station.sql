-- =====================================================
-- 环境监测站点模块 SQL 脚本
-- 文件名: sql/env/01_environmental_monitoring_station.sql
-- 说明  : 创建环境监测站点数据表和初始化数据
-- 作者  : Environmental Monitor Branch
-- 日期  : 2025-12-10
-- =====================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =====================================================
-- 1. 创建环境监测站点数据表
-- =====================================================

-- 创建环境监测站点表
CREATE TABLE IF NOT EXISTS `webgis_environmental_monitoring_station` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '站点ID',
  `name` varchar(100) NOT NULL COMMENT '站点名称',
  `station_type` varchar(50) NOT NULL COMMENT '监测站类型',
  `location` varchar(200) DEFAULT NULL COMMENT '建设单位',
  `maintenance_frequency` int DEFAULT 0 COMMENT '维修次数',
  `usage_date` date DEFAULT NULL COMMENT '使用日期',
  `attachment` varchar(500) DEFAULT NULL COMMENT '附属物',
  `longitude` decimal(10,7) DEFAULT NULL COMMENT '经度',
  `latitude` decimal(10,7) DEFAULT NULL COMMENT '纬度',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态(0:停用 1:启用)',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_name` (`name`),
  KEY `idx_station_type` (`station_type`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='环境监测站点表';

-- =====================================================
-- 2. 插入测试数据
-- =====================================================

-- 插入测试数据
INSERT INTO `webgis_environmental_monitoring_station` 
(`name`, `station_type`, `location`, `maintenance_frequency`, `usage_date`, `attachment`, `longitude`, `latitude`, `status`, `remark`, `creator`, `updater`, `tenant_id`) 
VALUES 
('北京环境监测站1号', '空气质量监测', '北京市朝阳区', 2, '2024-01-15', '温度传感器、湿度传感器', 116.4074, 39.9042, 1, '主要监测PM2.5和PM10', 'admin', 'admin', 1),
('上海水质监测站A', '水质监测', '上海市浦东新区', 1, '2024-02-20', '水质检测仪、pH传感器', 121.4737, 31.2304, 1, '监测黄浦江水质', 'admin', 'admin', 1),
('广州噪音监测点', '噪音监测', '广州市天河区', 0, '2024-03-10', '噪音检测仪', 113.2644, 23.1291, 1, '监测城市噪音污染', 'admin', 'admin', 1);

-- =====================================================
-- 3. 验证数据插入
-- =====================================================

-- 验证表创建和数据插入
SELECT 'Environmental Monitoring Station Table Created Successfully' as result;
SELECT COUNT(*) as total_records FROM webgis_environmental_monitoring_station;
SELECT * FROM webgis_environmental_monitoring_station ORDER BY id;

SET FOREIGN_KEY_CHECKS = 1;
