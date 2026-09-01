-- 追加导入：水质 2024-04、2024-05（tenant_id=1）
INSERT INTO shuizhi_water_quality (
  record_date, battery_voltage_v, total_dissolved_solids_gl, cod_mg_l,
  water_temperature_c, dissolved_oxygen_mg_l, turbidity_ntu, conductivity_ms_cm,
  chlorophyll_ug_l, cyanobacteria_ug_l, ph, ammonium_ion_mg_l,
  ammonia_nitrogen_mg_l, salinity_ppt, suspended_solids_mg_l, transparency_cm,
  creator, create_time, updater, update_time, deleted, tenant_id
) VALUES
('2024-05-01 00:00:00', 12.97, 25.57, 227.11, 14.32, 7.19, 165.08, 0.04, 12.14, 1.02, 6.85, 84.30, 84.52, 0.02, 165.28, 10.44, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1),
('2024-04-01 00:00:00', 12.98, 17.05, 204.33, 6.28, 7.98, 39.15, 0.03, 31.08, 0.88, 6.66, 51.64, 51.74, 0.01, 39.42, 38.10, 'sync_api', NOW(), 'sync_api', NOW(), 0, 1);

-- 验证
SELECT 'water_quality_after' AS t, COUNT(*) AS cnt, MIN(record_date) AS min_dt, MAX(record_date) AS max_dt 
FROM shuizhi_water_quality WHERE tenant_id=1;
