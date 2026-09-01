-- =============================================
-- 两栖动物监测（主表 + A/B/C 三个子表）
-- 03_amphib_monitor_schema.sql
-- =============================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================
-- A. Amphibian Survey Event (Main Table)
-- ============================================
CREATE TABLE IF NOT EXISTS `amphib_survey_event` (
  `id`              BIGINT NOT NULL AUTO_INCREMENT COMMENT '调查活动ID',
  `survey_code`     VARCHAR(100) DEFAULT NULL COMMENT '调查活动编号',
  `survey_type`     VARCHAR(50)  DEFAULT NULL COMMENT '调查类型',

  `site_name`       VARCHAR(255) DEFAULT NULL COMMENT '观测样地名称',
  `sample_code`     VARCHAR(50)  DEFAULT NULL COMMENT '样线/样方/陷阱编号',

  `survey_date`     DATE DEFAULT NULL COMMENT '日期',
  `start_time`      TIME DEFAULT NULL COMMENT '开始时间',
  `end_time`        TIME DEFAULT NULL COMMENT '结束时间',
  `observers`       VARCHAR(100) DEFAULT NULL COMMENT '观测人员',
  `recorder`        VARCHAR(100) DEFAULT NULL COMMENT '记录人员',

  `gps_start_lat`   DECIMAL(10,6) DEFAULT NULL COMMENT '起点/中心点 纬度',
  `gps_start_lon`   DECIMAL(10,6) DEFAULT NULL COMMENT '起点/中心点 经度',
  `gps_end_lat`     DECIMAL(10,6) DEFAULT NULL COMMENT '终点 纬度(样线法)',
  `gps_end_lon`     DECIMAL(10,6) DEFAULT NULL COMMENT '终点 经度(样线法)',
  `transect_length_m` DECIMAL(8,2)  DEFAULT NULL COMMENT '样线（带）/样方长度(m)',
  `transect_width_m`  DECIMAL(8,2)  DEFAULT NULL COMMENT '样线（带）/样方宽度(m)',
  `altitude_m`      DECIMAL(8,2)  DEFAULT NULL COMMENT '海拔(m)',

  `weather`         VARCHAR(50) DEFAULT NULL COMMENT '天气状况',
  `air_temp_c`      DECIMAL(5,2) DEFAULT NULL COMMENT '气温(℃)',
  `humidity_percent` DECIMAL(5,2) DEFAULT NULL COMMENT '湿度(%)',
  `water_temp_c`    DECIMAL(5,2) DEFAULT NULL COMMENT '水温(℃)',
  `water_ph`        DECIMAL(4,2) DEFAULT NULL COMMENT 'pH值',
  `water_depth_cm`  DECIMAL(6,2) DEFAULT NULL COMMENT '水深(cm)',

  `habitat_type`    VARCHAR(100) DEFAULT NULL COMMENT '生境类型',
  `shore_veg_type`  VARCHAR(100) DEFAULT NULL COMMENT '岸边植被类型',
  `disturbance`     TEXT DEFAULT NULL COMMENT '人为干扰类型和程度',
  `remark`          TEXT DEFAULT NULL COMMENT '备注',
  `attachment_urls`  TEXT DEFAULT NULL COMMENT '附件URLs(逗号分隔,支持图片和视频)',

  `tenant_id`     BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`        VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`        VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`        TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_survey_date` (`survey_date`),
  KEY `idx_sample_code` (`sample_code`),
  KEY `idx_site_name` (`site_name`),
  KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='两栖动物监测-调查活动主表（A/B/C公共信息）';

-- ============================================
-- B. Amphibian General Observation (子表A：常规观测)
-- ============================================
CREATE TABLE IF NOT EXISTS `amphib_obs_general_a` (
  `id`              BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `event_id`        BIGINT NOT NULL COMMENT '关联主表ID(amphib_survey_event.id)',

  `animal_id`       INT DEFAULT NULL COMMENT 'animal_id, ref bio_animals.animal_id',
  `species_cn`      VARCHAR(100) DEFAULT NULL COMMENT '中文名',
  `species_sci`     VARCHAR(100) DEFAULT NULL COMMENT '学名',

  `count_adult`     INT NOT NULL DEFAULT 0 COMMENT '成体数量',
  `count_subadult`  INT NOT NULL DEFAULT 0 COMMENT '亚成体数量',
  `count_larva`     INT NOT NULL DEFAULT 0 COMMENT '幼体数量',
  `count_tadpole`   INT NOT NULL DEFAULT 0 COMMENT '蝌蚪数量',
  `count_egg`       INT NOT NULL DEFAULT 0 COMMENT '卵数量',

  `sex`             VARCHAR(20) DEFAULT NULL COMMENT '性别',
  `body_length_cm`  DECIMAL(6,2) DEFAULT NULL COMMENT '体长(cm)',
  `body_weight_g`   DECIMAL(8,2) DEFAULT NULL COMMENT '体重(g)',

  `micro_habitat`   VARCHAR(100) DEFAULT NULL COMMENT '具体生境',
  `behavior_type`   VARCHAR(50)  DEFAULT NULL COMMENT '行为类型',
  `notes`           TEXT DEFAULT NULL COMMENT '备注',
  `remark_media`    VARCHAR(500) DEFAULT NULL COMMENT '备注附件',

  `tenant_id`     BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`        VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`        VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`        TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event` (`event_id`),
  KEY `idx_tenant` (`tenant_id`),
  KEY `idx_amphib_general_animal_id` (`animal_id`),

  CONSTRAINT `fk_amphib_general_event`
    FOREIGN KEY (`event_id`) REFERENCES `amphib_survey_event` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_amphib_general_animal`
    FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='两栖动物监测-常规观测记录（表A）';

-- ============================================
-- C. Amphibian Mark-Recapture (子表B：标记重捕)
-- ============================================
CREATE TABLE IF NOT EXISTS `amphib_obs_mark_recap_b` (
  `id`              BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `event_id`        BIGINT NOT NULL COMMENT '关联主表ID(amphib_survey_event.id)',

  `animal_id`       INT DEFAULT NULL COMMENT 'animal_id, ref bio_animals.animal_id',
  `species_cn`      VARCHAR(100) DEFAULT NULL COMMENT '中文名',
  `species_sci`     VARCHAR(100) DEFAULT NULL COMMENT '学名',

  `sex`             VARCHAR(20) DEFAULT NULL COMMENT '性别',
  `mark_id`         VARCHAR(100) DEFAULT NULL COMMENT '标记号',
  `capture_type`    VARCHAR(20) DEFAULT NULL COMMENT '类型：初捕/重捕',
  `recapture_time`  TIME DEFAULT NULL COMMENT '重捕时间',
  `recap_mark_id`   VARCHAR(100) DEFAULT NULL COMMENT '重捕-标记号',
  `habitat_detail`  VARCHAR(100) DEFAULT NULL COMMENT '捕获生境',
  `notes`           TEXT DEFAULT NULL COMMENT '备注',
  `remark_media`    VARCHAR(500) DEFAULT NULL COMMENT '备注附件',

  `tenant_id`     BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`        VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`        VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`        TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event` (`event_id`),
  KEY `idx_mark_id` (`mark_id`),
  KEY `idx_tenant` (`tenant_id`),
  KEY `idx_amphib_mark_recap_animal_id` (`animal_id`),

  CONSTRAINT `fk_amphib_mark_recap_event`
    FOREIGN KEY (`event_id`) REFERENCES `amphib_survey_event` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_amphib_mark_recap_animal`
    FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='两栖动物监测-标记重捕记录（表B）';

-- ============================================
-- D. Amphibian Camera Trap (子表C：红外相机)
-- ============================================
CREATE TABLE IF NOT EXISTS `amphib_camera_trap_c` (
  `id`              BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `event_id`        BIGINT NOT NULL COMMENT '关联主表ID(amphib_survey_event.id)',

  `camera_code`     VARCHAR(50) DEFAULT NULL COMMENT '相机号',
  `file_name`       VARCHAR(255) DEFAULT NULL COMMENT '文件名',
  `file_type`       VARCHAR(20) DEFAULT NULL COMMENT '文件类型',
  `shoot_time`      DATETIME DEFAULT NULL COMMENT '创建时间/拍摄时间',

  `animal_id`       INT DEFAULT NULL COMMENT 'animal_id, ref bio_animals.animal_id',
  `chinese_name`      VARCHAR(255) DEFAULT NULL COMMENT '中文名',
  `scientific_name`   VARCHAR(255) DEFAULT NULL COMMENT '学名',
  `count`           INT DEFAULT NULL COMMENT '数量',
  `is_effective`    VARCHAR(20) DEFAULT NULL COMMENT '是否有效',
  `notes`           TEXT DEFAULT NULL COMMENT '备注',
  `remark_media`    VARCHAR(500) DEFAULT NULL COMMENT '备注附件',
  `attachment_urls`  TEXT DEFAULT NULL COMMENT '附件URLs(逗号分隔,支持图片和视频)',

  `tenant_id`     BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`        VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`        VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`        TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event` (`event_id`),
  KEY `idx_camera_code` (`camera_code`),
  KEY `idx_shoot_time` (`shoot_time`),
  KEY `idx_tenant` (`tenant_id`),
  KEY `idx_amphib_camera_animal_id` (`animal_id`),

  CONSTRAINT `fk_amphib_camera_event`
    FOREIGN KEY (`event_id`) REFERENCES `amphib_survey_event` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_amphib_camera_animal`
    FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='两栖动物监测-红外相机记录（表C）';

SET FOREIGN_KEY_CHECKS = 1;
