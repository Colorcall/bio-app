-- 环境模块集中化迁移脚本（v1）
-- 约束：严格保持三类记录表的字段名与顺序不变；不新增列。
-- 数据库：请在执行前确认当前数据库为 ruoyi-vue-pro 或手动替换。

-- 1) 切换数据库
USE `ruoyi-vue-pro`;

-- 2) 备份原表（可选）。若库较大，请在运维窗口执行。
-- CREATE TABLE IF NOT EXISTS meteorology_record_bak LIKE meteorology_record;
-- INSERT INTO meteorology_record_bak SELECT * FROM meteorology_record;
-- CREATE TABLE IF NOT EXISTS sw_hydrology_record_bak LIKE sw_hydrology_record;
-- INSERT INTO sw_hydrology_record_bak SELECT * FROM sw_hydrology_record;
-- CREATE TABLE IF NOT EXISTS shuizhi_water_quality_bak LIKE shuizhi_water_quality;
-- INSERT INTO shuizhi_water_quality_bak SELECT * FROM shuizhi_water_quality;

-- 3) 创建环境模块集中表（结构完全复制，不改变字段与顺序）
CREATE TABLE IF NOT EXISTS `env_meteorology_record` LIKE `meteorology_record`;
CREATE TABLE IF NOT EXISTS `env_hydrology_record` LIKE `sw_hydrology_record`;
CREATE TABLE IF NOT EXISTS `env_water_quality_record` LIKE `shuizhi_water_quality`;

-- 4) 首次迁移数据（逐列全拷贝）
INSERT INTO `env_meteorology_record` SELECT * FROM `meteorology_record`;
INSERT INTO `env_hydrology_record` SELECT * FROM `sw_hydrology_record`;
INSERT INTO `env_water_quality_record` SELECT * FROM `shuizhi_water_quality`;

-- 5) 基本校验（行数一致性）
SELECT 'meteorology' AS tbl,
       (SELECT COUNT(1) FROM `meteorology_record`) AS src_cnt,
       (SELECT COUNT(1) FROM `env_meteorology_record`) AS dst_cnt;
SELECT 'hydrology' AS tbl,
       (SELECT COUNT(1) FROM `sw_hydrology_record`) AS src_cnt,
       (SELECT COUNT(1) FROM `env_hydrology_record`) AS dst_cnt;
SELECT 'water_quality' AS tbl,
       (SELECT COUNT(1) FROM `shuizhi_water_quality`) AS src_cnt,
       (SELECT COUNT(1) FROM `env_water_quality_record`) AS dst_cnt;

-- 6) 进一步抽样校验（按日期分组对比，若字段为 record_date 或检测日期字段不同，请按需调整）
-- 气象：
-- SELECT DATE(record_date) d, COUNT(1) c FROM meteorology_record GROUP BY DATE(record_date);
-- SELECT DATE(record_date) d, COUNT(1) c FROM env_meteorology_record GROUP BY DATE(record_date);
-- 水文：
-- SELECT DATE(record_date) d, COUNT(1) c FROM sw_hydrology_record GROUP BY DATE(record_date);
-- SELECT DATE(record_date) d, COUNT(1) c FROM env_hydrology_record GROUP BY DATE(record_date);
-- 水质：
-- SELECT DATE(record_date) d, COUNT(1) c FROM shuizhi_water_quality GROUP BY DATE(record_date);
-- SELECT DATE(record_date) d, COUNT(1) c FROM env_water_quality_record GROUP BY DATE(record_date);

-- 说明：根据你的要求，本脚本不在记录表中新增 protected_area_id。
-- 保护区维度的数据聚合与过滤请使用“站点名称以‘保护区名称’为前缀”的规约，例如：
--   WHERE station_name LIKE CONCAT(:protectedAreaName, '%')
-- 后续如需在环境模块新增“保护区启用监测类型”配置表，不影响本三张记录表结构。

-- 7) Scheme B: 为三类环境监测记录新增站点主键 ID 字段，并建立索引
-- 说明：station_pk_id 与 webgis_environmental_monitoring_station.id 关联
ALTER TABLE `env_water_quality_record`
    ADD COLUMN IF NOT EXISTS `station_pk_id` BIGINT NULL AFTER `id`;
CREATE INDEX IF NOT EXISTS `idx_env_wq_station_pk_id` ON `env_water_quality_record`(`station_pk_id`);

ALTER TABLE `env_hydrology_record`
    ADD COLUMN IF NOT EXISTS `station_pk_id` BIGINT NULL AFTER `id`;
CREATE INDEX IF NOT EXISTS `idx_env_hy_station_pk_id` ON `env_hydrology_record`(`station_pk_id`);

ALTER TABLE `env_meteorology_record`
    ADD COLUMN IF NOT EXISTS `station_pk_id` BIGINT NULL AFTER `id`;
CREATE INDEX IF NOT EXISTS `idx_env_mt_station_pk_id` ON `env_meteorology_record`(`station_pk_id`);

-- 8) 回填 station_pk_id（基于站点名称精确匹配）
UPDATE `env_water_quality_record` r
JOIN `webgis_environmental_monitoring_station` s
  ON TRIM(r.station_name) = TRIM(s.name)
SET r.station_pk_id = s.id
WHERE r.station_pk_id IS NULL;

UPDATE `env_hydrology_record` r
JOIN `webgis_environmental_monitoring_station` s
  ON TRIM(r.station_name) = TRIM(s.name)
SET r.station_pk_id = s.id
WHERE r.station_pk_id IS NULL;

UPDATE `env_meteorology_record` r
JOIN `webgis_environmental_monitoring_station` s
  ON TRIM(r.station_name) = TRIM(s.name)
SET r.station_pk_id = s.id
WHERE r.station_pk_id IS NULL;

-- 9) 可选校验：查看仍未能匹配到 station 的记录
SELECT 'env_water_quality_record' AS tbl, COUNT(1) AS null_station
FROM `env_water_quality_record` WHERE station_pk_id IS NULL;
SELECT 'env_hydrology_record' AS tbl, COUNT(1) AS null_station
FROM `env_hydrology_record` WHERE station_pk_id IS NULL;
SELECT 'env_meteorology_record' AS tbl, COUNT(1) AS null_station
FROM `env_meteorology_record` WHERE station_pk_id IS NULL;
