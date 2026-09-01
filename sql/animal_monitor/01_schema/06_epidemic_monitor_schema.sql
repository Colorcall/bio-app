-- =============================================
-- 疫源疫病监测模块核心表结构
-- =============================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================
-- 1. 监测点/监测站信息表
-- ============================================
CREATE TABLE IF NOT EXISTS `bio_epidemic_station` (
  `id`              BIGINT NOT NULL AUTO_INCREMENT COMMENT '监测站ID',
  `dept_id`         BIGINT DEFAULT NULL COMMENT '所属管理单位',
  `station_name`    VARCHAR(100) NOT NULL COMMENT '监测站名称(如：海吉管理站)',
  `station_level`   VARCHAR(50) DEFAULT NULL COMMENT '监测站级别',
  `principal`       VARCHAR(50) DEFAULT NULL COMMENT '负责人',
  `contact_phone`   VARCHAR(20) DEFAULT NULL COMMENT '联系电话',
  `notes`           VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `attachment_urls` VARCHAR(1000) DEFAULT NULL COMMENT '图片视频等附件',

  `tenant_id`       BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`         VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`         VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`         TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='疫源疫病监测站信息表';


-- ============================================
-- 2. 疫源疫病监测记录表 (基于导入模板拉平结构)
-- ============================================
CREATE TABLE IF NOT EXISTS `bio_epidemic_record` (
  `id`                BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `station_id`        BIGINT NOT NULL COMMENT '关联的监测站ID',
  
  `monitor_date`      DATE NOT NULL COMMENT '日期',
  `species_name`      VARCHAR(255) DEFAULT NULL COMMENT '物种名称',
  `population_count`  INT DEFAULT NULL COMMENT '种群数量',
  `longitude`         DECIMAL(10,6) DEFAULT NULL COMMENT '经度',
  `latitude`          DECIMAL(10,6) DEFAULT NULL COMMENT '纬度',
  `eco_features`      VARCHAR(500) DEFAULT NULL COMMENT '生态特征',
  `monitor_user`      VARCHAR(100) DEFAULT NULL COMMENT '监测人',
  `patrol_route`      VARCHAR(255) DEFAULT NULL COMMENT '巡护路线（观测点）',

  `notes`             VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `attachment_urls`   VARCHAR(1000) DEFAULT NULL COMMENT '图片视频等附件',

  `tenant_id`         BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`           VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`           VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`           TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_station_id` (`station_id`),
  KEY `idx_monitor_date` (`monitor_date`),
  KEY `idx_tenant_id` (`tenant_id`),
  CONSTRAINT `fk_epidemic_record_station`
    FOREIGN KEY (`station_id`) REFERENCES `bio_epidemic_station` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='疫源疫病监测记录表';

SET FOREIGN_KEY_CHECKS = 1;
