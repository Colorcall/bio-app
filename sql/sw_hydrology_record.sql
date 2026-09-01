-- 水文监测记录表
CREATE TABLE IF NOT EXISTS `sw_hydrology_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `station_pk_id` bigint DEFAULT NULL COMMENT '关联监测站点ID',
  `station_name` varchar(100) DEFAULT NULL COMMENT '站点名称',
  `record_date` datetime NOT NULL COMMENT '日期',
  `battery_voltage_v` decimal(10,2) DEFAULT NULL COMMENT '电池电压（V）',
  `cumulative_flow_m3` decimal(15,3) DEFAULT NULL COMMENT '累计流量（m³）',
  `average_velocity_ms` decimal(10,3) DEFAULT NULL COMMENT '平均流速（m/s）',
  `average_flow_m3s` decimal(10,3) DEFAULT NULL COMMENT '平均流量（m³/s）',
  `water_depth_m` decimal(10,3) DEFAULT NULL COMMENT '水深（m）',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_station_name` (`station_name`),
  KEY `idx_record_date` (`record_date`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='水文监测记录表';
