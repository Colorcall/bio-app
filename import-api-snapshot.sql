-- 导入来自外部监测网站的“月汇总”快照数据（仅当前租户 tenant_id=1）
-- 本脚本会清理相同时间窗后再写入，确保“只保留同步数据”

-- 1) 先清空两表（如已在前面清空，可重复执行保持幂等）
DELETE FROM shuizhi_water_quality WHERE tenant_id = 1;
DELETE FROM sw_hydrology_record WHERE tenant_id = 1;

-- 2) 写入水质监测（目前拿到 10 个自然月：2024-06 ~ 2025-03）
INSERT INTO shuizhi_water_quality (
  record_date, battery_voltage_v, total_dissolved_solids_gl, cod_mg_l,
  water_temperature_c, dissolved_oxygen_mg_l, turbidity_ntu, conductivity_ms_cm,
  chlorophyll_ug_l, cyanobacteria_ug_l, ph, ammonium_ion_mg_l,
  ammonia_nitrogen_mg_l, salinity_ppt, suspended_solids_mg_l, transparency_cm,
  creator, create_time, updater, update_time, deleted, tenant_id
) VALUES
('2025-03-01 00:00:00', 12.74, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2025-02-01 00:00:00', 12.46, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2025-01-01 00:00:00', 12.03, 23.34, 211.76, 11.32, 5.12, 450.90, 0.06, 5.49, 2.28, 6.76, 93.36, 93.10, 0.03, 454.80, 4.23, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-12-01 00:00:00', 12.43, 33.07, 300.00, 11.32, 5.12, 450.90, 0.06, 5.49, 2.28, 6.76, 93.36, 93.10, 0.03, 454.80, 4.23, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-11-01 00:00:00', 12.57, 33.07, 300.00, 11.32, 5.12, 450.90, 0.06, 5.49, 2.28, 6.76, 93.36, 93.10, 0.03, 454.80, 4.23, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-10-01 00:00:00', 12.79, 29.90, 253.82, 11.88, 5.28, 483.19, 0.06, 5.24, 2.29, 6.79, 93.57, 93.53, 29.26, 475.62, 4.15, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-09-01 00:00:00', 12.90, 14.11, 37.88, 21.98, 2.94, 435.61, 0.03, 1.51, 3.12, 6.49, 211.59, 212.72, 0.02, 437.58, 8.55, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-08-01 00:00:00', 12.96, 20.74, 52.98, 25.17, 1.11, 115.81, 0.03, 4.14, 1.63, 6.42, 207.02, 208.45, 0.02, 114.87, 11.28, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-07-01 00:00:00', 13.01, 17.37, 252.17, 25.07, 1.63, 289.47, 0.03, 3.20, 0.87, 6.48, 182.85, 183.90, 0.02, 289.52, 6.15, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-06-01 00:00:00', 13.01, 23.10, 276.13, 19.69, 3.23, 210.41, 0.04, 1.84, 1.05, 6.50, 106.39, 106.83, 0.02, 210.49, 7.64, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1);

-- TODO：若提供 2024-04、2024-05 两个月的响应，将继续补齐 12 条完整月份

-- 3) 写入水文监测（5 个自然月：2024-04 ~ 2024-08）
INSERT INTO sw_hydrology_record (
  record_date, battery_voltage_v, cumulative_flow_m3, average_velocity_ms,
  average_flow_m3s, water_depth_m,
  creator, create_time, updater, update_time, deleted, tenant_id
) VALUES
('2024-08-01 00:00:00', 12.89, 5599.76, 0.18, 9.21, 1.37, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-07-01 00:00:00', 12.96, 5246.28, 0.17, 8.67, 1.40, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-06-01 00:00:00', 12.92, 8128.36, 0.40, 13.40, 0.88, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-05-01 00:00:00', 12.89, 2695.40, 0.19, 4.45, 0.63, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-04-01 00:00:00', 12.88, 3951.88, 0.19, 6.33, 0.84, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1);

-- 4) 验证统计
SELECT 'water_quality_after' AS t, COUNT(*) AS cnt, MIN(record_date) AS min_dt, MAX(record_date) AS max_dt FROM shuizhi_water_quality WHERE tenant_id=1;
SELECT 'hydrology_after' AS t, COUNT(*) AS cnt, MIN(record_date) AS min_dt, MAX(record_date) AS max_dt FROM sw_hydrology_record WHERE tenant_id=1;
