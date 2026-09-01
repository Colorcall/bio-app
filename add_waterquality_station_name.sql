-- 为水质监测表添加站点名称字段
ALTER TABLE shuizhi_water_quality ADD COLUMN station_name VARCHAR(100) COMMENT '站点名称' AFTER id;

-- 回填现有12条数据的站点名称为"三江国家保护区"
UPDATE shuizhi_water_quality SET station_name = '三江国家保护区' WHERE station_name IS NULL OR station_name = '';
