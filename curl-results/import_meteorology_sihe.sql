SET NAMES utf8mb4;
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2026-01-01 00:00:00',
  11.48, NULL, 1016.62, NULL, 71.61, 1.34, 0,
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
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-12-01 00:00:00',
  12.32, NULL, 1013.16, NULL, 66.6, 2, 0.2,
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
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-11-01 00:00:00',
  12.54, NULL, 1011.04, NULL, 72.85, 1.66, 14.8,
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
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-10-01 00:00:00',
  12.85, NULL, 1015.86, NULL, 64.9, 1.53, 23.2,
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
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-09-01 00:00:00',
  12.95, NULL, 1005.06, NULL, 77.39, 1.14, 0,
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
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-08-01 00:00:00',
  13.02, NULL, 1000.82, NULL, 81.96, 0.74, 7.2,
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
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-07-01 00:00:00',
  13.08, NULL, 998.43, NULL, 78.22, 1.06, 28.2,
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
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-06-01 00:00:00',
  13.06, NULL, 996.5, NULL, 76, 0.97, 18.2,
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
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-05-01 00:00:00',
  12.98, NULL, 1000.24, NULL, 68.92, 1.29, 59.8,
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
  '9d07f2fc-0e11-4666-8c81-94a8e9318846', '四合', '2025-04-01 00:00:00',
  12.93, NULL, 1002.93, NULL, 69.04, 1.44, 24,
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
