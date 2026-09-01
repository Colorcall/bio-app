SET NAMES utf8mb4;
INSERT INTO qx_meteorology_record (
  station_id, station_name, record_date,
  battery_voltage_v, wind_direction_deg, atmospheric_pressure_hpa, air_temperature_c, air_humidity_pct, wind_speed_ms, rainfall_mm,
  create_time, update_time
) VALUES (
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2026-01-01 00:00:00',
  11.72, 169.36, 1007.16, -22.67, 70.76, 3.82, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-12-01 00:00:00',
  12.21, 178.52, 1011.08, -18.34, 73.12, 3.91, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-11-01 00:00:00',
  12.43, 187.43, 1010.27, -6.31, 77.35, 3.6, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-10-01 00:00:00',
  12.79, 229.05, 1015.07, 3.9, 68.79, 3.43, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-09-01 00:00:00',
  12.92, 191.57, 1004.81, 16.73, 79.68, 3.59, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-08-01 00:00:00',
  12.99, 171.52, 1001.12, 20.89, 83.61, 2.61, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-07-01 00:00:00',
  13.05, 185.28, 998.63, 24.88, 81.55, 3.44, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-06-01 00:00:00',
  13.04, 172.79, 996.69, 21.01, 78.11, 3.3, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-05-01 00:00:00',
  12.99, 181.02, 1000.37, 14.01, 72.33, 3.65, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-04-01 00:00:00',
  12.91, 165.99, 1003.21, 7.25, 72.64, 3.26, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-03-01 00:00:00',
  12.82, 187.71, 1009.45, -6.95, 70.17, 3.9, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-02-01 00:00:00',
  12.41, 187.83, 1010.42, -13.99, 72.53, 3.02, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2025-01-01 00:00:00',
  12.01, 164.09, 1014.89, -19.98, 77.01, 2.94, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2024-12-01 00:00:00',
  12.6, 178.69, 1010.02, -19.16, 75.48, 3.21, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2024-11-01 00:00:00',
  12.61, 203.79, 1013.1, -4.09, 76.85, 3.85, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2024-10-01 00:00:00',
  12.83, 212.96, 1012.9, 6.82, 68.1, 4.33, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2024-09-01 00:00:00',
  12.95, 214.66, 1007.08, 15.03, 76.04, 4.1, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2024-08-01 00:00:00',
  12.98, 135.88, 1002.11, 21.96, 83.63, 3.65, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2024-07-01 00:00:00',
  13.05, 136.23, 997.85, 22.44, 82.83, 3.57, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2024-06-01 00:00:00',
  13.03, 126.4, 1000.01, 16.97, 79.78, 3.84, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2024-05-01 00:00:00',
  13, 167.66, 1003.02, 12.39, 64.46, 4.5, 0,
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
  '17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9', '抓吉', '2024-04-01 00:00:00',
  13.02, 225.13, 1004.68, 10.53, 58.14, 4.53, 0,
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
