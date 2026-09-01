-- 气象监测记录表（多站点）
CREATE TABLE IF NOT EXISTS `qx_meteorology_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `station_id` varchar(100) NOT NULL COMMENT '站点标识（设备ID）',
  `station_name` varchar(100) DEFAULT NULL COMMENT '站点名称（抓吉/四合）',
  `record_date` datetime NOT NULL COMMENT '日期',
  `battery_voltage_v` decimal(18,6) DEFAULT NULL COMMENT '电池电压（V）',
  `wind_direction_deg` decimal(18,6) DEFAULT NULL COMMENT '风向（°）',
  `atmospheric_pressure_hpa` decimal(18,6) DEFAULT NULL COMMENT '大气压力（hpa）',
  `air_temperature_c` decimal(18,6) DEFAULT NULL COMMENT '空气温度（℃）',
  `air_humidity_pct` decimal(18,6) DEFAULT NULL COMMENT '空气湿度（%）',
  `wind_speed_ms` decimal(18,6) DEFAULT NULL COMMENT '风速（m/s）',
  `rainfall_mm` decimal(18,6) DEFAULT NULL COMMENT '雨量（mm）',
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `tenant_id` bigint DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_station_time` (`station_id`, `record_date`),
  KEY `idx_record_date` (`record_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='气象监测记录';
