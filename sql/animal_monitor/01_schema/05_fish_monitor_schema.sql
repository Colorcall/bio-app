-- =============================================
-- 鱼类监测（主表 + A/B/C/D 四个子表）
-- 05_fish_monitor_schema.sql
-- =============================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================
-- A. Fish Survey Event (Main Table)
-- ============================================
CREATE TABLE IF NOT EXISTS `fish_survey_event` (
  `id`              BIGINT NOT NULL AUTO_INCREMENT COMMENT '调查活动ID',
  `survey_code`     VARCHAR(100) DEFAULT NULL COMMENT '调查活动编号',
  `survey_type`     VARCHAR(50) DEFAULT NULL COMMENT '调查类型',

  `water_body`      VARCHAR(100) DEFAULT NULL COMMENT '水体名称',
  `section_name`    VARCHAR(100) DEFAULT NULL COMMENT '断面/样点名称',
  `survey_date`     DATE DEFAULT NULL COMMENT '日期',
  `time_start`      TIME DEFAULT NULL COMMENT '开始时间',
  `observers`       VARCHAR(100) DEFAULT NULL COMMENT '观测人员',

  `gps_lat`         DECIMAL(10,6) DEFAULT NULL COMMENT '纬度',
  `gps_lon`         DECIMAL(10,6) DEFAULT NULL COMMENT '经度',
  `altitude_m`      DECIMAL(8,2)  DEFAULT NULL COMMENT '海拔(m)',

  `weather`         VARCHAR(50) DEFAULT NULL COMMENT '天气',
  `water_temp_c`    DECIMAL(5,2) DEFAULT NULL COMMENT '水温(℃)',
  `ph_value`        DECIMAL(4,2) DEFAULT NULL COMMENT 'pH值',
  `do_value`        DECIMAL(6,2) DEFAULT NULL COMMENT '溶氧量(mg/L)',
  `transparency_cm` DECIMAL(8,2) DEFAULT NULL COMMENT '透明度(cm)',
  `conductivity_us_cm` DECIMAL(10,2) DEFAULT NULL COMMENT '电导率(µs/cm)',
  `substrate_type`  VARCHAR(50) DEFAULT NULL COMMENT '底质类型',
  `habitat_desc`    TEXT DEFAULT NULL COMMENT '生境/干扰描述',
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
  KEY `idx_water_body` (`water_body`),
  KEY `idx_section_name` (`section_name`),
  KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）';


-- ============================================
-- B. Adult Catch (子表A：渔获物与生物学测量)
-- ============================================
CREATE TABLE IF NOT EXISTS `fish_obs_adult_catch_a` (
  `id`                BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `event_id`          BIGINT NOT NULL COMMENT '关联主表ID(fish_survey_event.id)',

  `animal_id`         INT DEFAULT NULL COMMENT 'animal_id, ref bio_animals.animal_id',
  `chinese_name`      VARCHAR(255) DEFAULT NULL COMMENT '中文名',
  `scientific_name`   VARCHAR(255) DEFAULT NULL COMMENT '学名',
  `gear_method`       VARCHAR(50)  DEFAULT NULL COMMENT '渔具渔法',

  `count`             INT DEFAULT NULL COMMENT '数量(尾)',
  `weight_total_g`    DECIMAL(12,2) DEFAULT NULL COMMENT '总重量(g)',

  `specimen_no`       VARCHAR(50) DEFAULT NULL COMMENT '标本号',
  `length_total_mm`   DECIMAL(10,2) DEFAULT NULL COMMENT '全长(mm)',
  `length_body_mm`    DECIMAL(10,2) DEFAULT NULL COMMENT '体长(mm)',
  `weight_body_g`     DECIMAL(12,2) DEFAULT NULL COMMENT '个体体重(g)',
  `sex`               VARCHAR(10) DEFAULT NULL COMMENT '性别',
  `maturity_stage`    VARCHAR(50) DEFAULT NULL COMMENT '性腺成熟度(I-VI期)',
  `intestine_fullness` INT DEFAULT NULL COMMENT '肠管充塞度(0-5级)',

  `photo_file`        VARCHAR(255) DEFAULT NULL COMMENT '标本照片文件名',
  `dna_sample_code`   VARCHAR(50) DEFAULT NULL COMMENT '分子材料编号',

  `remark`            TEXT DEFAULT NULL COMMENT '备注',
  `remark_media`      VARCHAR(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注附件（图片/视频URL）',

  `tenant_id`     BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`        VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`        VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`        TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event` (`event_id`),
  KEY `idx_gear_method` (`gear_method`),
  KEY `idx_fish_catch_animal_id` (`animal_id`),
  KEY `idx_tenant` (`tenant_id`),

  CONSTRAINT `fk_fish_catch_event`
    FOREIGN KEY (`event_id`) REFERENCES `fish_survey_event` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_fish_catch_animal`
    FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='鱼类监测-渔获物与生物学测量（表A）';


-- ============================================
-- C. Early Resource (子表B：鱼卵仔鱼)
-- ============================================
CREATE TABLE IF NOT EXISTS `fish_obs_early_resource_b` (
  `id`                BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `event_id`          BIGINT NOT NULL COMMENT '关联主表ID(fish_survey_event.id)',

  `section_position`  VARCHAR(50) DEFAULT NULL COMMENT '采样位点',
  `water_layer`       VARCHAR(20) DEFAULT NULL COMMENT '水层',
  `water_depth_m`     DECIMAL(8,2) DEFAULT NULL COMMENT '水深(m)',
  `flow_velocity_m_s` DECIMAL(8,3) DEFAULT NULL COMMENT '网口流速(m/s)',
  `net_angle_deg`     DECIMAL(6,2) DEFAULT NULL COMMENT '网口倾角(°)',
  `duration_min`      DECIMAL(8,2) DEFAULT NULL COMMENT '采样持续时间(min)',

  `animal_id`         INT DEFAULT NULL COMMENT 'animal_id, ref bio_animals.animal_id',
  `chinese_name`      VARCHAR(255) DEFAULT NULL COMMENT '中文名',
  `scientific_name`   VARCHAR(255) DEFAULT NULL COMMENT '学名',
  `egg_count`         INT NOT NULL DEFAULT 0 COMMENT '鱼卵数',
  `larva_count`       INT NOT NULL DEFAULT 0 COMMENT '仔鱼数',
  `juvenile_count`    INT NOT NULL DEFAULT 0 COMMENT '稚鱼数',
  `dev_stage`         VARCHAR(100) DEFAULT NULL COMMENT '发育期描述',

  `remark`            TEXT DEFAULT NULL COMMENT '备注',
  `remark_media`      VARCHAR(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注附件（图片/视频URL）',

  `tenant_id`     BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`        VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`        VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`        TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event` (`event_id`),
  KEY `idx_section_position` (`section_position`),
  KEY `idx_water_layer` (`water_layer`),
  KEY `idx_fish_early_animal_id` (`animal_id`),
  KEY `idx_tenant` (`tenant_id`),

  CONSTRAINT `fk_fish_early_event`
    FOREIGN KEY (`event_id`) REFERENCES `fish_survey_event` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_fish_early_animal`
    FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='鱼类监测-早期资源（鱼卵仔鱼，表B）';


-- ============================================
-- D. Sonar (子表C：声呐探测)
-- ============================================
CREATE TABLE IF NOT EXISTS `fish_obs_sonar_c` (
  `id`                BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `event_id`          BIGINT NOT NULL COMMENT '关联主表ID(fish_survey_event.id)',

  `time_point`        TIME DEFAULT NULL COMMENT '探测时间点',
  `lat_end`           DECIMAL(10,6) DEFAULT NULL COMMENT '终点纬度',
  `lon_end`           DECIMAL(10,6) DEFAULT NULL COMMENT '终点经度',
  `water_depth_m`     DECIMAL(8,2) DEFAULT NULL COMMENT '水深(m)',
  `detect_width_m`    DECIMAL(8,2) DEFAULT NULL COMMENT '探测宽度(m)',
  `fish_count_echo`   INT DEFAULT NULL COMMENT '探测到的信号/尾数',

  `remark`            TEXT DEFAULT NULL COMMENT '备注',
  `remark_media`      VARCHAR(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注附件（图片/视频URL）',

  `tenant_id`     BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`        VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`        VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`        TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event` (`event_id`),
  KEY `idx_time_point` (`time_point`),
  KEY `idx_tenant` (`tenant_id`),

  CONSTRAINT `fk_fish_sonar_event`
    FOREIGN KEY (`event_id`) REFERENCES `fish_survey_event` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='鱼类监测-声呐探测（表C）';


-- ============================================
-- E. Mark-Recapture (子表D：标记重捕)
-- ============================================
CREATE TABLE IF NOT EXISTS `fish_obs_mark_recap_d` (
  `id`                BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `event_id`          BIGINT NOT NULL COMMENT '关联主表ID(fish_survey_event.id)',

  `tag_code`          VARCHAR(50) DEFAULT NULL COMMENT '标记号/牌号',
  `action_type`       VARCHAR(20) DEFAULT NULL COMMENT '类型：放流/回捕',

  `animal_id`         INT DEFAULT NULL COMMENT 'animal_id, ref bio_animals.animal_id',
  `chinese_name`      VARCHAR(255) DEFAULT NULL COMMENT '中文名',
  `scientific_name`   VARCHAR(255) DEFAULT NULL COMMENT '学名',

-- 放流数据 (对应"标记放流尾数", "放流时间")
  `release_count` INT DEFAULT 0 COMMENT '标记放流尾数',
  `release_time` DATETIME COMMENT '放流时间',
    
  -- 捕捞数据 (对应"捕捞尾数", "捕捞时间")
  `capture_total_count` INT DEFAULT 0 COMMENT '捕捞总尾数',
  `capture_time` DATETIME COMMENT '捕捞时间',
    
  -- 重捕数据 (对应"捕捞标记鱼尾数")
  `recapture_marked_count` INT DEFAULT 0 COMMENT '捕捞中含标记鱼尾数',
  
  `notes`             TEXT DEFAULT NULL COMMENT '备注',
  `remark_media`      VARCHAR(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注附件（图片/视频URL）',

  `tenant_id`     BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`        VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`        VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`        TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event` (`event_id`),
  KEY `idx_tag_code` (`tag_code`),
  KEY `idx_fish_mark_recap_animal_id` (`animal_id`),
  KEY `idx_tenant` (`tenant_id`),

  CONSTRAINT `fk_fish_mark_recap_event`
    FOREIGN KEY (`event_id`) REFERENCES `fish_survey_event` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_fish_mark_recap_animal`
    FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='鱼类监测-标记重捕（表D）';

SET FOREIGN_KEY_CHECKS = 1;
