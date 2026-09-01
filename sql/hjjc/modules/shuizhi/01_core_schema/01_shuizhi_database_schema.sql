-- 水质监测模块 - 核心表结构
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `shuizhi_water_quality`;
CREATE TABLE `shuizhi_water_quality` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '序号',
  `record_date` datetime NOT NULL COMMENT '日期',
  `battery_voltage_v` decimal(6,2) DEFAULT NULL COMMENT '电池电压(V)',
  `total_dissolved_solids_gl` decimal(10,3) DEFAULT NULL COMMENT '总溶解固体(g/L)',
  `cod_mg_l` decimal(10,3) DEFAULT NULL COMMENT 'COD(mg/L)',
  `water_temperature_c` decimal(5,2) DEFAULT NULL COMMENT '水温(degC)',
  `dissolved_oxygen_mg_l` decimal(10,3) DEFAULT NULL COMMENT '溶解氧(mg/L)',
  `turbidity_ntu` decimal(10,2) DEFAULT NULL COMMENT '浊度(NTU)',
  `conductivity_ms_cm` decimal(10,3) DEFAULT NULL COMMENT '电导率(mS/cm)',
  `chlorophyll_ug_l` decimal(10,3) DEFAULT NULL COMMENT '叶绿素(ug/L)',
  `cyanobacteria_ug_l` decimal(10,3) DEFAULT NULL COMMENT '蓝绿藻(ug/L)',
  `ph` decimal(4,2) DEFAULT NULL COMMENT 'PH(deg)',
  `ammonium_ion_mg_l` decimal(10,3) DEFAULT NULL COMMENT '铵离子(mg/L)',
  `ammonia_nitrogen_mg_l` decimal(10,3) DEFAULT NULL COMMENT '氨氮(mg/L)',
  `salinity_ppt` decimal(10,3) DEFAULT NULL COMMENT '盐度(ppt)',
  `suspended_solids_mg_l` decimal(10,3) DEFAULT NULL COMMENT '悬浮物(mg/L)',
  `transparency_cm` decimal(10,1) DEFAULT NULL COMMENT '透明度(cm)',
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_record_date` (`record_date`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='水质监测记录';

SET FOREIGN_KEY_CHECKS = 1;
