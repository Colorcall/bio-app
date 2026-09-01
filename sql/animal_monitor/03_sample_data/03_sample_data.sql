-- 动物监测模块示例数据 (可选)
-- 用于在全新环境中创建 1 条兽类监测记录 + 1 条鸟类监测记录，方便前端列表快速看到效果
-- 使用方法: mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/03_sample_data/03_sample_data.sql

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ==========================================
-- 1. 兽类监测示例记录
-- ==========================================

-- 插入一条兽类监测主记录
INSERT INTO `monitor_record_main` (
  `record_code`, `survey_date`, `note_taker`,
  `survey_location`, `sample_linenumber`,
  `longitude_latitude_starting_point_spline`, `longitude_latitude_sample_line_stop`,
  `monitoring_area`, `habitat`, `weather`, `gender`, `notes`,
  `tenant_id`, `creator`
) VALUES (
  'M20250001', NOW(), '张三',
  '示例样线A', 'L001',
  '126.5000,41.8000', '126.5200,41.8200',
  '栅格A01', '针阔混交林', '晴', '不区分', '示例兽类监测记录，仅用于模板演示',
  1, 'admin'
);

SET @mammalRecordId = LAST_INSERT_ID();

-- 插入一条兽类监测物种明细（不强制绑定 bio_animals，animal_id 允许为空）
INSERT INTO `mammal_monitor_record_species` (
  `record_id`, `species_name`,
  `coordinate_elevation_start_point_spline`, `coordinate_elevation_end_point_spline`,
  `length_along_sample`, `individual_count`, `trace_count`, `trace_type`,
  `slope`, `slope_orientation`, `slope_position`,
  `dominant_tree_species`, `forest_age`, `perspective`,
  `remarks`, `tenant_id`, `creator`
) VALUES (
  @mammalRecordId, '野猪',
  '1200', '1250',
  '500', 3, 2, '粪便',
  '30°', '南坡', '中坡',
  '红松', '中龄林', '50%',
  '示例物种明细，仅用于模板演示', 1, 'admin'
);

-- ==========================================
-- 2. 鸟类监测示例记录
-- ==========================================

-- 插入一条鸟类观测事件主记录
INSERT INTO `bird_observation_event` (
  `event_date`, `observer`, `location_name`,
  `longitude`, `latitude`, `altitude`,
  `weather`, `temperature`,
  `observation_goal`, `observation_method`,
  `report_id`, `notes`, `tenant_id`, `creator`
) VALUES (
  CURRENT_DATE(), '李四', '示例水域样点B',
  126.6000, 41.8500, 850,
  '晴', 18.5,
  '冬季水鸟同步调查', '样点观测',
  11, '示例鸟类观测事件，仅用于模板演示', 1, 'admin'
);

SET @birdEventId = LAST_INSERT_ID();

-- 插入一条鸟类样点/样线/分区观测细节示例
INSERT INTO `bird_survey_detail` (
  `event_id`, `sample_code`, `habitat_type`, `disturbance_type`, `disturbance_intensity`,
  `start_time`, `end_time`,
  `latin_name`, `scientific_name`, `family_name`, `order_name`,
  `protection_level`, `count_adult`, `count_juvenile`,
  `behavior_type`, `distance_measure`, `wind_direction`, `wind_speed`, `group_code`,
  `tenant_id`, `creator`
) VALUES (
  @birdEventId, 'P001', '湖泊湿地', '无明显干扰', '低',
  '08:00:00', '09:00:00',
  'Anas platyrhynchos', '绿头鸭', '鸭科', '雁形目',
  '无危', 15, 3,
  '觅食', 50.0, '北风', 2.5, 'G001',
  1, 'admin'
);

-- 插入一条鸟体测量示例
INSERT INTO `bird_measurement` (
  `event_id`, `collection_code`, `collection_method`,
  `latin_name`, `scientific_name`, `family_name`, `order_name`,
  `sex`, `age_class`,
  `weight_g`, `total_length_cm`, `tail_length_cm`, `wing_length_cm`,
  `tarsus_length_cm`, `bill_length_cm`, `iris_color`,
  `tenant_id`, `creator`
) VALUES (
  @birdEventId, 'C001', '雾网捕获',
  'Anas platyrhynchos', '绿头鸭', '鸭科', '雁形目',
  '雄', '成鸟',
  1200, 60.0, 20.0, 30.0,
  6.5, 5.2, '棕色',
  1, 'admin'
);

-- 插入一条红外相机记录示例
INSERT INTO `bird_camera_trap_record` (
  `event_id`, `sample_point_code`, `camera_code`,
  `setup_date`, `retrieval_date`, `camera_status`,
  `media_sequence`, `capture_date`, `capture_time`,
  `latin_name`, `scientific_name`, `family_name`, `order_name`,
  `count`, `behavior_type`,
  `tenant_id`, `creator`
) VALUES (
  @birdEventId, 'SP001', 'CAM-01',
  CURRENT_DATE() - INTERVAL 7 DAY, CURRENT_DATE(), '正常',
  'http://example.com/media/bird1.jpg,http://example.com/media/bird2.jpg', CURRENT_DATE(), '06:30:00',
  'Anas platyrhynchos', '绿头鸭', '鸭科', '雁形目',
  5, '觅食',
  1, 'admin'
);

-- ==========================================
-- 3. 鱼类监测字典（调查类型）
-- ==========================================

INSERT INTO `system_dict_type` (
  `name`, `type`, `status`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`
)
SELECT
  '鱼类监测调查类型', 'fish_survey_type', 0, '鱼类监测-调查活动主表 surveyType',
  '1', NOW(), '1', NOW(), b'0', NULL
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_type` WHERE `type` = 'fish_survey_type' AND `deleted` = b'0'
);

INSERT INTO `system_dict_data` (
  `sort`, `label`, `value`, `dict_type`,
  `status`, `color_type`, `css_class`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT 1, '渔获物', 'A', 'fish_survey_type', 0, 'primary', '', '表A', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'fish_survey_type' AND `value` = 'A' AND `deleted` = b'0'
);

INSERT INTO `system_dict_data` (
  `sort`, `label`, `value`, `dict_type`,
  `status`, `color_type`, `css_class`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT 2, '早期资源', 'B', 'fish_survey_type', 0, 'success', '', '表B', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'fish_survey_type' AND `value` = 'B' AND `deleted` = b'0'
);

INSERT INTO `system_dict_data` (
  `sort`, `label`, `value`, `dict_type`,
  `status`, `color_type`, `css_class`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT 3, '声呐', 'C', 'fish_survey_type', 0, 'warning', '', '表C', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'fish_survey_type' AND `value` = 'C' AND `deleted` = b'0'
);

INSERT INTO `system_dict_data` (
  `sort`, `label`, `value`, `dict_type`,
  `status`, `color_type`, `css_class`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT 4, '标记重捕', 'D', 'fish_survey_type', 0, 'danger', '', '表D', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'fish_survey_type' AND `value` = 'D' AND `deleted` = b'0'
);

-- ==========================================
-- 4. 两栖动物监测字典（调查类型）
-- ==========================================

INSERT INTO `system_dict_type` (
  `name`, `type`, `status`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`
)
SELECT
  '两栖动物监测调查类型', 'amphib_survey_type', 0, '两栖动物监测-调查活动主表 surveyType',
  '1', NOW(), '1', NOW(), b'0', NULL
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_type` WHERE `type` = 'amphib_survey_type' AND `deleted` = b'0'
);

INSERT INTO `system_dict_data` (
  `sort`, `label`, `value`, `dict_type`,
  `status`, `color_type`, `css_class`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT 1, '常规观测记录', 'A', 'amphib_survey_type', 0, 'primary', '', '表A', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'amphib_survey_type' AND `value` = 'A' AND `deleted` = b'0'
);

INSERT INTO `system_dict_data` (
  `sort`, `label`, `value`, `dict_type`,
  `status`, `color_type`, `css_class`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT 2, '标记重捕记录', 'B', 'amphib_survey_type', 0, 'success', '', '表B', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'amphib_survey_type' AND `value` = 'B' AND `deleted` = b'0'
);

INSERT INTO `system_dict_data` (
  `sort`, `label`, `value`, `dict_type`,
  `status`, `color_type`, `css_class`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT 3, '红外相机记录', 'C', 'amphib_survey_type', 0, 'warning', '', '表C', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'amphib_survey_type' AND `value` = 'C' AND `deleted` = b'0'
);

-- ==========================================
-- 5. 爬行动物监测字典（调查类型）
-- ==========================================

INSERT INTO `system_dict_type` (
  `name`, `type`, `status`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`
)
SELECT
  '爬行动物监测调查类型', 'reptile_survey_type', 0, '爬行动物监测-调查活动主表 surveyType',
  '1', NOW(), '1', NOW(), b'0', NULL
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_type` WHERE `type` = 'reptile_survey_type' AND `deleted` = b'0'
);

INSERT INTO `system_dict_data` (
  `sort`, `label`, `value`, `dict_type`,
  `status`, `color_type`, `css_class`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT 1, '常规观测记录', 'A', 'reptile_survey_type', 0, 'primary', '', '表A', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'reptile_survey_type' AND `value` = 'A' AND `deleted` = b'0'
);

INSERT INTO `system_dict_data` (
  `sort`, `label`, `value`, `dict_type`,
  `status`, `color_type`, `css_class`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT 2, '标记重捕记录', 'B', 'reptile_survey_type', 0, 'success', '', '表B', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'reptile_survey_type' AND `value` = 'B' AND `deleted` = b'0'
);

INSERT INTO `system_dict_data` (
  `sort`, `label`, `value`, `dict_type`,
  `status`, `color_type`, `css_class`, `remark`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT 3, '红外相机记录', 'C', 'reptile_survey_type', 0, 'warning', '', '表C', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'reptile_survey_type' AND `value` = 'C' AND `deleted` = b'0'
);

SET FOREIGN_KEY_CHECKS = 1;

-- 验证示例数据插入情况（可选）
SELECT 'monitor_record_main' AS table_name, COUNT(*) AS cnt FROM monitor_record_main
UNION ALL
SELECT 'mammal_monitor_record_species', COUNT(*) FROM mammal_monitor_record_species
UNION ALL
SELECT 'bird_observation_event', COUNT(*) FROM bird_observation_event
UNION ALL
SELECT 'bird_survey_detail', COUNT(*) FROM bird_survey_detail
UNION ALL
SELECT 'bird_measurement', COUNT(*) FROM bird_measurement
UNION ALL
SELECT 'bird_camera_trap_record', COUNT(*) FROM bird_camera_trap_record;
