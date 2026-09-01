SET NAMES utf8mb4;
START TRANSACTION;
UPDATE shuizhi_water_quality
SET station_name = '三江国家保护区水质监测站';
COMMIT;

START TRANSACTION;
UPDATE sw_hydrology_record
SET station_name = '三江国家保护区水文监测站';
COMMIT;

START TRANSACTION;
UPDATE meteorology_record
SET station_name = '三江国家保护区抓吉气象监测站'
WHERE station_name = '抓吉';
UPDATE meteorology_record
SET station_name = '三江国家保护区四合监测站'
WHERE station_name = '四合';
COMMIT;
