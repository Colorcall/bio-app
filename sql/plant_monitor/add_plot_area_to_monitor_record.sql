ALTER TABLE `plant_monitor_record`
  ADD COLUMN `plot_area` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '样地面积' AFTER `quadrat_size`;
