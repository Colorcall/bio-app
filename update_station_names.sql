SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

-- 清空所有站点名称
UPDATE shuizhi_water_quality SET station_name = NULL;

-- 重新设置站点名称
UPDATE shuizhi_water_quality SET station_name = '三江国家保护区';

-- 验证结果
SELECT id, 
       HEX(station_name) as hex_value,
       CHAR_LENGTH(station_name) as char_length,
       LENGTH(station_name) as byte_length
FROM shuizhi_water_quality 
LIMIT 3;
