SET NAMES utf8mb4;
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-03-01 00:00:00',
  12.83, 169.32, 1010.15, -5.21, 66.6, 1.67, 46.6,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-02-01 00:00:00',
  12.11, 150.77, 1012.05, -10.43, 68.28, 1.5, 3.8,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-01-01 00:00:00',
  12.08, 160.39, 1015.92, -18.78, 74.63, 0.76, 0,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2024-12-01 00:00:00',
  12.52, 138.59, 1011.84, -16.45, 71.03, 1.66, 0,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2024-11-01 00:00:00',
  12.65, 170.99, 1014.24, -3.03, 73.44, 1.92, 15.8,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2024-10-01 00:00:00',
  12.89, 140.84, 1013.73, 7.9, 64.05, 1.99, 39.4,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2024-09-01 00:00:00',
  12.99, 137.06, 1007.6, 15.88, 74.57, 1.56, 0,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2024-08-01 00:00:00',
  13.02, 161.33, 1001.73, 22.61, 84.04, 0.74, 2.4,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2024-07-01 00:00:00',
  12.13, 164.46, 997.45, 18.37, 75.8, 0.71, 13.4,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2024-06-01 00:00:00',
  12.08, 157.59, 999.64, 13.33, 73.94, 1.03, 21.8,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2024-05-01 00:00:00',
  12.16, 180.6, 1003.05, 9.47, 59.74, 1.73, 43.8,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2024-04-01 00:00:00',
  13, 166.55, 1005.99, 11.11, 61.6, 2.23, 7.8,
  NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
  battery_voltage_v=VALUES(battery_voltage_v),
  wind_direction_deg=VALUES(wind_direction_deg),
  atmospheric_pressure_hpa=VALUES(atmospheric_pressure_hpa),
  air_temperature_c=VALUES(air_temperature_c),
  air_humidity_pct=VALUES(air_humidity_pct),
  wind_speed_ms=VALUES(wind_speed_ms),
  rainfall_mm=VALUES(rainfall_mm),
  update_time=NOW();
