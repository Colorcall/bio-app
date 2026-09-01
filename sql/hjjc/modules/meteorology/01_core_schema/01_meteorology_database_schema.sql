SET NAMES utf8mb4;

-- ============================================================
-- 气象监测模块 - 数据库表结构
-- ============================================================

-- ----------------------------
-- 气象监测记录表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `meteorology_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `station_id` varchar(100) NOT NULL COMMENT '站点标识（设备ID）',
  `station_name` varchar(100) DEFAULT NULL COMMENT '站点名称（抓吉/四合）',
  `record_date` datetime NOT NULL COMMENT '日期',
  `battery_voltage_v` decimal(10,2) DEFAULT NULL COMMENT '电池电压（V）',
  `wind_direction_deg` decimal(10,2) DEFAULT NULL COMMENT '风向（°）',
  `atmospheric_pressure_hpa` decimal(10,2) DEFAULT NULL COMMENT '大气压力（hpa）',
  `air_temperature_c` decimal(10,2) DEFAULT NULL COMMENT '空气温度（℃）',
  `air_humidity_pct` decimal(10,2) DEFAULT NULL COMMENT '空气湿度（%）',
  `wind_speed_ms` decimal(10,2) DEFAULT NULL COMMENT '风速（m/s）',
  `rainfall_mm` decimal(10,2) DEFAULT NULL COMMENT '雨量（mm）',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_station_date` (`station_id`, `record_date`),
  KEY `idx_record_date` (`record_date`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='气象监测记录表';

-- ----------------------------
-- 数据迁移（如果存在旧表）
-- ----------------------------
-- 从旧的 qx_meteorology_record 表迁移数据到新表
INSERT INTO `meteorology_record` (
  `station_id`, `station_name`, `record_date`, `battery_voltage_v`, 
  `wind_direction_deg`, `atmospheric_pressure_hpa`, `air_temperature_c`, 
  `air_humidity_pct`, `wind_speed_ms`, `rainfall_mm`, 
  `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`
)
SELECT 
  `station_id`, `station_name`, `record_date`, `battery_voltage_v`, 
  `wind_direction_deg`, `atmospheric_pressure_hpa`, `air_temperature_c`, 
  `air_humidity_pct`, `wind_speed_ms`, `rainfall_mm`, 
  `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`
FROM `qx_meteorology_record`
WHERE EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'qx_meteorology_record')
  AND NOT EXISTS (
    SELECT 1 FROM `meteorology_record` mr 
    WHERE mr.`station_id` = `qx_meteorology_record`.`station_id` 
    AND mr.`record_date` = `qx_meteorology_record`.`record_date`
  );

-- 验证表结构
SELECT 
    TABLE_NAME,
    TABLE_COMMENT,
    TABLE_ROWS,
    CREATE_TIME,
    UPDATE_TIME
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'meteorology_record';

-- 完成提示
SELECT '✅ 气象监测数据库表结构创建完成！' AS result;
