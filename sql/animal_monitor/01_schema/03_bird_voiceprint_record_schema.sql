-- =============================================
-- 鸟类多样性观测-声纹记录 子表
-- 03_bird_voiceprint_record_schema.sql
-- 关联主表：bird_observation_event.id
-- =============================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================
-- G. Bird Voiceprint Record（声纹记录，从表）
-- ============================================
CREATE TABLE IF NOT EXISTS `bird_voiceprint_record` (
  `id`                     BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `event_id`               BIGINT NOT NULL COMMENT '关联主表ID(bird_observation_event.id)',

  `recording_code`         VARCHAR(64)  DEFAULT NULL COMMENT '录音编号',
  `recording_url`          VARCHAR(1000) DEFAULT NULL COMMENT '录音文件URL(可多个，逗号分隔)',
  `recording_duration_sec` DOUBLE DEFAULT NULL COMMENT '录音时长(秒)',

  `record_date`            DATE DEFAULT NULL COMMENT '录音日期',
  `record_time`            TIME DEFAULT NULL COMMENT '录音时间',

  `latin_name`             VARCHAR(255) DEFAULT NULL COMMENT '拉丁名',
  `scientific_name`        VARCHAR(255) DEFAULT NULL COMMENT '种名',
  `animal_id`              INT DEFAULT NULL COMMENT 'animal_id, ref bio_animals.animal_id',
  `family_name`            VARCHAR(255) DEFAULT NULL COMMENT '科',
  `order_name`             VARCHAR(255) DEFAULT NULL COMMENT '目',

  `behavior_type`          VARCHAR(100) DEFAULT NULL COMMENT '行为类型(鸣叫/求偶/警戒等)',
  `count`                  INT DEFAULT NULL COMMENT '个体数量',
  `device_model`           VARCHAR(128) DEFAULT NULL COMMENT '录音设备型号',
  `notes`                  VARCHAR(1024) DEFAULT NULL COMMENT '备注',

  `tenant_id`   BIGINT NOT NULL DEFAULT 0 COMMENT '租户编号',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator`     VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `updater`     VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `deleted`     TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',

  PRIMARY KEY (`id`),
  KEY `idx_event`           (`event_id`),
  KEY `idx_recording_code`  (`recording_code`),
  KEY `idx_record_date`     (`record_date`),
  KEY `idx_scientific_name` (`scientific_name`),
  KEY `idx_tenant`          (`tenant_id`),
  KEY `idx_bird_voiceprint_animal_id` (`animal_id`),

  CONSTRAINT `fk_bird_voiceprint_event`
    FOREIGN KEY (`event_id`) REFERENCES `bird_observation_event` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_bird_voiceprint_animal`
    FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='鸟类多样性观测-声纹记录表';

SET FOREIGN_KEY_CHECKS = 1;
