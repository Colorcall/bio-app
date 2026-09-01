-- 更新所有记录的站点名称（列已存在）

-- 更新所有记录的站点名称
UPDATE shuizhi_water_quality SET station_name = '三江国家保护区' WHERE station_name IS NULL;

-- 验证更新结果
SELECT COUNT(*) as total_count, 
       SUM(CASE WHEN station_name = '三江国家保护区' THEN 1 ELSE 0 END) as updated_count
FROM shuizhi_water_quality;
