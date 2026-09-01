-- 生成水质监测测试数据
-- 清除现有测试数据
DELETE FROM shuizhi_water_quality WHERE record_date >= DATE_SUB(NOW(), INTERVAL 7 DAY);

-- 插入新的水质监测测试数据
INSERT INTO shuizhi_water_quality (
    record_date, battery_voltage_v, total_dissolved_solids_gl, cod_mg_l, 
    water_temperature_c, dissolved_oxygen_mg_l, turbidity_ntu, conductivity_ms_cm,
    chlorophyll_ug_l, cyanobacteria_ug_l, ph, ammonium_ion_mg_l, 
    ammonia_nitrogen_mg_l, salinity_ppt, suspended_solids_mg_l, transparency_cm,
    creator, create_time, updater, update_time, deleted, tenant_id
) VALUES 
-- 最近7天的数据，每6小时一条记录
(DATE_SUB(NOW(), INTERVAL 6 DAY), 12.5, 155.2, 22.1, 16.8, 7.5, 5.2, 320.5, 12.3, 2.1, 7.2, 0.8, 1.2, 0.15, 18.5, 85.2, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 5 DAY), 12.6, 148.7, 21.5, 17.2, 7.8, 4.9, 315.2, 11.8, 1.9, 7.3, 0.7, 1.1, 0.12, 17.2, 87.5, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 4 DAY), 12.4, 162.1, 23.8, 15.9, 7.2, 6.1, 335.8, 13.5, 2.8, 7.1, 0.9, 1.4, 0.18, 19.8, 82.1, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 3 DAY), 12.7, 151.3, 20.9, 18.1, 8.1, 4.5, 308.7, 10.9, 1.6, 7.4, 0.6, 0.9, 0.11, 16.5, 89.3, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 2 DAY), 12.3, 159.8, 24.2, 16.5, 7.6, 5.8, 328.4, 12.7, 2.5, 7.0, 0.8, 1.3, 0.16, 18.9, 83.7, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 1 DAY), 12.8, 145.6, 19.7, 17.8, 8.3, 4.2, 302.1, 11.2, 1.4, 7.5, 0.5, 0.8, 0.09, 15.8, 91.2, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 12 HOUR), 12.5, 153.4, 22.6, 17.1, 7.9, 5.1, 318.9, 12.1, 2.0, 7.2, 0.7, 1.0, 0.13, 17.6, 86.8, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 6 HOUR), 12.6, 157.2, 21.3, 16.9, 7.7, 5.4, 322.6, 11.9, 2.2, 7.3, 0.8, 1.1, 0.14, 18.1, 85.9, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 3 HOUR), 12.4, 149.8, 23.1, 17.5, 8.0, 4.8, 312.3, 12.5, 1.8, 7.1, 0.6, 1.2, 0.12, 17.3, 87.6, 'system', NOW(), 'system', NOW(), 0, 1),
(NOW(), 12.7, 154.1, 20.8, 17.3, 8.2, 5.0, 316.7, 11.7, 1.9, 7.4, 0.7, 0.9, 0.13, 16.9, 88.4, 'system', NOW(), 'system', NOW(), 0, 1);

-- 清除现有水文监测测试数据
DELETE FROM sw_hydrology_record WHERE record_date >= DATE_SUB(NOW(), INTERVAL 7 DAY);

-- 插入新的水文监测测试数据
INSERT INTO sw_hydrology_record (
    record_date, battery_voltage_v, cumulative_flow_m3, average_velocity_ms, 
    average_flow_m3s, water_depth_m,
    creator, create_time, updater, update_time, deleted, tenant_id
) VALUES 
-- 最近7天的数据，每6小时一条记录
(DATE_SUB(NOW(), INTERVAL 6 DAY), 12.8, 5599.76, 0.18, 2.1, 1.85, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 5 DAY), 12.9, 5246.28, 0.17, 2.0, 1.82, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 4 DAY), 12.7, 6128.36, 0.21, 2.3, 1.95, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 3 DAY), 13.0, 4695.40, 0.15, 1.9, 1.75, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 2 DAY), 12.6, 5951.88, 0.19, 2.2, 1.88, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 1 DAY), 12.9, 4521.65, 0.16, 1.8, 1.72, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 12 HOUR), 12.8, 5785.23, 0.18, 2.1, 1.86, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 6 HOUR), 12.7, 5432.17, 0.17, 2.0, 1.83, 'system', NOW(), 'system', NOW(), 0, 1),
(DATE_SUB(NOW(), INTERVAL 3 HOUR), 12.9, 6089.45, 0.20, 2.2, 1.91, 'system', NOW(), 'system', NOW(), 0, 1),
(NOW(), 13.0, 5678.92, 0.18, 2.1, 1.87, 'system', NOW(), 'system', NOW(), 0, 1);

-- 查询验证数据
SELECT '=== 水质监测数据 ===' as info;
SELECT COUNT(*) as total_count, 
       MIN(record_date) as earliest_date, 
       MAX(record_date) as latest_date 
FROM shuizhi_water_quality 
WHERE record_date >= DATE_SUB(NOW(), INTERVAL 7 DAY);

SELECT '=== 水文监测数据 ===' as info;
SELECT COUNT(*) as total_count, 
       MIN(record_date) as earliest_date, 
       MAX(record_date) as latest_date 
FROM sw_hydrology_record 
WHERE record_date >= DATE_SUB(NOW(), INTERVAL 7 DAY);

-- 显示最新的几条记录
SELECT '=== 最新水质数据 ===' as info;
SELECT record_date, battery_voltage_v, water_temperature_c, ph, dissolved_oxygen_mg_l 
FROM shuizhi_water_quality 
ORDER BY record_date DESC 
LIMIT 5;

SELECT '=== 最新水文数据 ===' as info;
SELECT record_date, battery_voltage_v, cumulative_flow_m3, average_velocity_ms, water_depth_m 
FROM sw_hydrology_record 
ORDER BY record_date DESC 
LIMIT 5;
