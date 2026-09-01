-- =============================================
-- 鸟类监测模块核心表结构
-- 01_animal_monitor_schema.sql，仅包含鸟类相关四张表
-- =============================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================
-- C. Bird Observation Event (Main Table)
-- ============================================
CREATE TABLE IF NOT EXISTS `bird_observation_event` (
  `id`              BIGINT NOT NULL AUTO_INCREMENT COMMENT '观测事件ID',
  `event_date`      DATE NOT NULL COMMENT '日期',
  `observer`        VARCHAR(100) DEFAULT NULL COMMENT '观测/记录者',
  `location_name`   VARCHAR(255) DEFAULT NULL COMMENT '地点名称',
  `longitude`       FLOAT DEFAULT NULL COMMENT '经度',
  `latitude`        FLOAT DEFAULT NULL COMMENT '纬度',
  `altitude`        FLOAT DEFAULT NULL COMMENT '海拔',
  `weather`         VARCHAR(50) DEFAULT NULL COMMENT '天气',
  `temperature`     FLOAT DEFAULT NULL COMMENT '温度',
  `observation_goal`   VARCHAR(255) DEFAULT NULL COMMENT '观测目标',
  `observation_method` VARCHAR(100) DEFAULT NULL COMMENT '观测方法',
  `report_id`       VARCHAR(64) DEFAULT NULL COMMENT '观测报告ID',
  `notes`           TEXT DEFAULT NULL COMMENT '备注',

  `tenant_id`     BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`        VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`        VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`        TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event_date` (`event_date`),
  KEY `idx_location` (`location_name`),
  KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='鸟类多样性观测-观测事件主表';


-- ============================================
-- D. Bird Survey Detail (样点/样线/分区观测细节，从表)
-- ============================================
CREATE TABLE IF NOT EXISTS `bird_survey_detail` (
  `id`                   BIGINT NOT NULL AUTO_INCREMENT COMMENT '细节ID',
  `event_id`             BIGINT NOT NULL COMMENT '关联主表ID(bird_observation_event.id)',

  `sample_code`          VARCHAR(50)  DEFAULT NULL COMMENT '样方/线/点编号',
  `habitat_type`         VARCHAR(100) DEFAULT NULL COMMENT '生境类型',
  `disturbance_type`     VARCHAR(100) DEFAULT NULL COMMENT '人为干扰类型',
  `disturbance_intensity`VARCHAR(20)  DEFAULT NULL COMMENT '人为干扰强度',

  `start_time`           TIME DEFAULT NULL COMMENT '开始时间',
  `end_time`             TIME DEFAULT NULL COMMENT '结束时间',

  `latin_name`           VARCHAR(255) DEFAULT NULL COMMENT '拉丁名',
  `scientific_name`      VARCHAR(255) DEFAULT NULL COMMENT '种名',
  `animal_id`            INT NULL COMMENT 'animal_id, ref bio_animals.animal_id',
  `family_name`          VARCHAR(255) DEFAULT NULL COMMENT '科',
  `order_name`           VARCHAR(255) DEFAULT NULL COMMENT '目',
  `protection_level`     VARCHAR(255) DEFAULT NULL COMMENT '保护级别',
  `count_adult`          INT DEFAULT NULL COMMENT '数量（成体）',
  `count_juvenile`       INT DEFAULT NULL COMMENT '数量（幼体）',
  `behavior_type`        VARCHAR(100) DEFAULT NULL COMMENT '行为类型',
  `distance_measure`     FLOAT DEFAULT NULL COMMENT '距离信息',
  `wind_direction`       VARCHAR(20)  DEFAULT NULL COMMENT '风向',
  `wind_speed`           DECIMAL(4,1) DEFAULT NULL COMMENT '风速(m/s)',
  `group_code`           VARCHAR(50) DEFAULT NULL COMMENT '群体编号',

  `tenant_id`   BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`      VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`      VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`      TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event`      (`event_id`),
  KEY `idx_sample`     (`sample_code`),
  KEY `idx_scientific_name`   (`scientific_name`),
  KEY `idx_tenant`     (`tenant_id`),
  KEY `idx_bird_survey_animal_id` (`animal_id`),

  CONSTRAINT `fk_bird_survey_detail_event`
    FOREIGN KEY (`event_id`) REFERENCES `bird_observation_event` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_bird_survey_animal`
    FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='鸟类多样性观测-样点/样线/分区观测细节';


-- ============================================
-- E. Bird Measurement（鸟体测量，从表）
-- ============================================
CREATE TABLE IF NOT EXISTS `bird_measurement` (
  `id`                   BIGINT NOT NULL AUTO_INCREMENT COMMENT '测量ID',
  `event_id`             BIGINT NOT NULL COMMENT '关联主表ID(bird_observation_event.id)',

  `collection_code`      VARCHAR(50)  DEFAULT NULL COMMENT '采集编号',
  `collection_method`    VARCHAR(100) DEFAULT NULL COMMENT '采集方式',

  `latin_name`           VARCHAR(255) DEFAULT NULL COMMENT '拉丁名',
  `scientific_name`      VARCHAR(255) DEFAULT NULL COMMENT '种名',
  `family_name`          VARCHAR(255) DEFAULT NULL COMMENT '科',
  `order_name`           VARCHAR(255) DEFAULT NULL COMMENT '目',
  `sex`                  VARCHAR(20)  DEFAULT NULL COMMENT '性别',
  `age_class`            VARCHAR(20)  DEFAULT NULL COMMENT '成幼',
  `weight_g`             FLOAT DEFAULT NULL COMMENT '体重 (g)',
  `total_length_cm`      FLOAT DEFAULT NULL COMMENT '全长 (cm)',
  `tail_length_cm`       FLOAT DEFAULT NULL COMMENT '尾长 (cm)',
  `wing_length_cm`       FLOAT DEFAULT NULL COMMENT '翅长 (cm)',
  `tarsus_length_cm`     FLOAT DEFAULT NULL COMMENT '跗跖长 (cm)',
  `bill_length_cm`       FLOAT DEFAULT NULL COMMENT '喙长 (cm)',
  `iris_color`           VARCHAR(50) DEFAULT NULL COMMENT '虹膜颜色',
  `animal_id`            INT DEFAULT NULL COMMENT 'animal_id, ref bio_animals.animal_id',

  `tenant_id`   BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`      VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`      VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`      TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event`           (`event_id`),
  KEY `idx_collection_code` (`collection_code`),
  KEY `idx_scientific_name`        (`scientific_name`),
  KEY `idx_tenant`          (`tenant_id`),
  KEY `idx_bird_measurement_animal_id` (`animal_id`),

  CONSTRAINT `fk_bird_measurement_event`
    FOREIGN KEY (`event_id`) REFERENCES `bird_observation_event` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_bird_measurement_animal`
    FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='鸟类多样性观测-鸟体测量数据';


-- ============================================
-- F. Bird Camera Trap Record（红外相机记录，从表）
-- ============================================
CREATE TABLE IF NOT EXISTS `bird_camera_trap_record` (
  `id`                   BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `event_id`             BIGINT NOT NULL COMMENT '关联主表ID(bird_observation_event.id)',

  `sample_point_code`    VARCHAR(50)  DEFAULT NULL COMMENT '样点编号',
  `camera_code`          VARCHAR(50)  DEFAULT NULL COMMENT '相机编号',
  `setup_date`           DATE DEFAULT NULL COMMENT '安放日期',
  `retrieval_date`       DATE DEFAULT NULL COMMENT '回收日期',
  `camera_status`        VARCHAR(50)  DEFAULT NULL COMMENT '相机工作状态',
  `media_sequence`       VARCHAR(1000) DEFAULT NULL COMMENT '照片/视频URL列表',
  `capture_date`         DATE DEFAULT NULL COMMENT '拍摄日期',
  `capture_time`         TIME DEFAULT NULL COMMENT '拍摄时间',
  `latin_name`           VARCHAR(255) DEFAULT NULL COMMENT '拉丁名',
  `scientific_name`      VARCHAR(255) DEFAULT NULL COMMENT '种名',
  `animal_id`            INT DEFAULT NULL COMMENT 'animal_id, ref bio_animals.animal_id',
  `family_name`          VARCHAR(255) DEFAULT NULL COMMENT '科',
  `order_name`           VARCHAR(255) DEFAULT NULL COMMENT '目',
  `count`                INT DEFAULT NULL COMMENT '数量',
  `behavior_type`        VARCHAR(100) DEFAULT NULL COMMENT '行为类型',

  `tenant_id`   BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`      VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`      VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`      TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event`         (`event_id`),
  KEY `idx_sample_point`  (`sample_point_code`),
  KEY `idx_camera_code`   (`camera_code`),
  KEY `idx_capture_date`  (`capture_date`),
  KEY `idx_scientific_name`      (`scientific_name`),
  KEY `idx_tenant`        (`tenant_id`),
  KEY `idx_bird_camera_trap_animal_id` (`animal_id`),

  CONSTRAINT `fk_bird_camera_trap_animal`
    FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`),
  CONSTRAINT `fk_bird_camera_trap_event`
    FOREIGN KEY (`event_id`) REFERENCES `bird_observation_event` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='鸟类多样性观测-红外相机记录表';

SET FOREIGN_KEY_CHECKS = 1;
