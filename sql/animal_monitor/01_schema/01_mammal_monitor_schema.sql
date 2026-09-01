-- =============================================
-- 兽类监测模块核心表结构
-- 包含 monitor_record_main + mammal_monitor_record_species + mammal_camera_trap
-- =============================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================
-- A. Mammal Monitoring Main Table
-- ============================================
CREATE TABLE IF NOT EXISTS `monitor_record_main` (
  `id`            BIGINT NOT NULL AUTO_INCREMENT COMMENT '监测记录ID',
  `record_code`   VARCHAR(50) NOT NULL COMMENT '记录编号',
  `survey_type`   VARCHAR(50) DEFAULT NULL COMMENT '调查类型(样线调查/红外相机)',
  `survey_date`   DATETIME NOT NULL COMMENT '调查日期时间',
  `note_taker`    VARCHAR(100) DEFAULT NULL COMMENT '记录人',

  `survey_location` VARCHAR(255) DEFAULT NULL COMMENT '调查地点名称',
  `sample_linenumber` VARCHAR(50) DEFAULT NULL COMMENT '样线编号',
  `longitude_latitude_starting_point_spline` VARCHAR(255) DEFAULT NULL COMMENT '样线起点经纬度',
  `longitude_latitude_sample_line_stop`      VARCHAR(255) DEFAULT NULL COMMENT '样线终点经纬度',
  `monitoring_area`  VARCHAR(255) DEFAULT NULL COMMENT '监测区域/栅格',
  `habitat`       VARCHAR(255) DEFAULT NULL COMMENT '栖息生境',
  `weather`       VARCHAR(50)  DEFAULT NULL COMMENT '天气',
  `notes`         TEXT DEFAULT NULL COMMENT '备注',
  `attachment_urls` TEXT DEFAULT NULL COMMENT '附件URLs(逗号分隔)',

  `tenant_id`     BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`        VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`        VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`        TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_record_import_group_tenant` (`record_code`,`survey_type`,`survey_date`,`note_taker`,`survey_location`,`sample_linenumber`,`tenant_id`),
  KEY `idx_survey_date` (`survey_date`),
  KEY `idx_sample_line` (`sample_linenumber`),
  KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='兽类监测记录主表（公共信息）';


-- ============================================
-- B. Mammal Species Detail per Monitoring Record
-- ============================================
CREATE TABLE IF NOT EXISTS `mammal_monitor_record_species` (
  `id`        BIGINT NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  `record_id` BIGINT NOT NULL COMMENT '关联主表ID(monitor_record_main.id)',

  `species_name` VARCHAR(255) DEFAULT NULL COMMENT '物种名',
  `animal_id` INT NULL COMMENT 'animal_id, ref bio_animals.animal_id',
  `individual_count` INT DEFAULT NULL COMMENT '数量',

  `coordinate_elevation_start_point_spline` VARCHAR(255) DEFAULT NULL COMMENT '样线起点海拔',
  `coordinate_elevation_end_point_spline`   VARCHAR(255) DEFAULT NULL COMMENT '样线终点海拔',

  `length_along_sample` VARCHAR(255) DEFAULT NULL COMMENT '沿样线长度/m',
  `trace_type`          VARCHAR(100) DEFAULT NULL COMMENT '痕迹类型',
    `trace_count` INT DEFAULT NULL COMMENT '痕迹数量',
  `slope`               VARCHAR(255) DEFAULT NULL COMMENT '坡度',
  `slope_orientation`   VARCHAR(255) DEFAULT NULL COMMENT '坡向',
  `slope_position`      VARCHAR(255) DEFAULT NULL COMMENT '坡位',
  `dominant_tree_species` VARCHAR(255) DEFAULT NULL COMMENT '优势树种',
  `forest_age`            VARCHAR(255) DEFAULT NULL COMMENT '森林年龄',
  `perspective`           VARCHAR(255) DEFAULT NULL COMMENT '透视度',

  `remarks`    TEXT DEFAULT NULL COMMENT '备注',
  `remark_media` VARCHAR(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '物种明细多媒体附件(逗号分隔)',

  `tenant_id`   BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`      VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`      VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`      TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_record`  (`record_id`),
  KEY `idx_tenant`  (`tenant_id`),
  KEY `idx_mammal_animal_id` (`animal_id`),

  CONSTRAINT `fk_mammal_record_species_record`
    FOREIGN KEY (`record_id`) REFERENCES `monitor_record_main` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_mammal_species_animal`
    FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='兽类监测记录-物种明细（仅兽类专属字段，已移除调查人员 investigators）';


-- ============================================
-- C. Mammal Camera Trap Records
-- ============================================
CREATE TABLE IF NOT EXISTS `mammal_camera_trap` (
  `id`            BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `record_id`     BIGINT NOT NULL COMMENT '关联主表ID(monitor_record_main.id)',

  `camera_code`   VARCHAR(50)  DEFAULT NULL COMMENT '相机号',
  `file_name`     VARCHAR(255) DEFAULT NULL COMMENT '文件名',
  `file_type`     VARCHAR(50)  DEFAULT NULL COMMENT '文件类型',
  `shoot_time`    DATETIME     DEFAULT NULL COMMENT '创建时间/拍摄时间',
  `animal_id`     INT          DEFAULT NULL COMMENT 'animal_id, ref bio_animals.animal_id',
  `chinese_name`  VARCHAR(255) DEFAULT NULL COMMENT '中文名',
  `scientific_name` VARCHAR(255) DEFAULT NULL COMMENT '学名',
  `count`         INT          DEFAULT NULL COMMENT '数量',
  `behavior_type` VARCHAR(100) DEFAULT NULL COMMENT '行为类型',
  `is_effective`  VARCHAR(50)  DEFAULT NULL COMMENT '是否有效',
  `notes`         TEXT         DEFAULT NULL COMMENT '备注',
  `attachment_urls` TEXT       DEFAULT NULL COMMENT '附件URLs(逗号分隔)',

  `tenant_id`     BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`       VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`       VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`       TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_record`  (`record_id`),
  KEY `idx_tenant`  (`tenant_id`),
  KEY `idx_mammal_camera_animal_id` (`animal_id`),

  CONSTRAINT `fk_mammal_camera_trap_record`
    FOREIGN KEY (`record_id`) REFERENCES `monitor_record_main` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='兽类监测-红外相机记录';

SET FOREIGN_KEY_CHECKS = 1;
