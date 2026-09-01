-- =============================================
-- WebGIS Temporal Layer Support
-- Add time dimension support for layers
-- =============================================

-- Add temporal columns to webgis_layer table
-- Check if columns exist before adding
SET @dbname = DATABASE();
SET @tablename = 'webgis_layer';

-- Add time_enabled column
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS 
WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = 'time_enabled';
SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE webgis_layer ADD COLUMN time_enabled BIT(1) DEFAULT b''0'' COMMENT ''是否支持时序查询''',
    'SELECT ''Column time_enabled already exists'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add time_dimension_name column
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS 
WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = 'time_dimension_name';
SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE webgis_layer ADD COLUMN time_dimension_name VARCHAR(50) DEFAULT ''time'' COMMENT ''时间维度名称''',
    'SELECT ''Column time_dimension_name already exists'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add time_start column
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS 
WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = 'time_start';
SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE webgis_layer ADD COLUMN time_start DATETIME COMMENT ''时间范围开始''',
    'SELECT ''Column time_start already exists'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add time_end column
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS 
WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = 'time_end';
SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE webgis_layer ADD COLUMN time_end DATETIME COMMENT ''时间范围结束''',
    'SELECT ''Column time_end already exists'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add time_default column
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS 
WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = 'time_default';
SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE webgis_layer ADD COLUMN time_default DATETIME COMMENT ''默认时间''',
    'SELECT ''Column time_default already exists'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add time_resolution column
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS 
WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = 'time_resolution';
SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE webgis_layer ADD COLUMN time_resolution VARCHAR(20) COMMENT ''时间分辨率: hour/day/week/month/year''',
    'SELECT ''Column time_resolution already exists'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add time_steps column
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS 
WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = 'time_steps';
SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE webgis_layer ADD COLUMN time_steps TEXT COMMENT ''预定义时间步长(JSON数组)''',
    'SELECT ''Column time_steps already exists'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add time_units column
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS 
WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = 'time_units';
SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE webgis_layer ADD COLUMN time_units VARCHAR(20) DEFAULT ''ISO8601'' COMMENT ''时间单位格式''',
    'SELECT ''Column time_units already exists'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add index for time-enabled layers query (if not exists)
SET @index_exists = 0;
SELECT COUNT(*) INTO @index_exists FROM information_schema.STATISTICS 
WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND INDEX_NAME = 'idx_time_enabled';
SET @sql = IF(@index_exists = 0, 
    'CREATE INDEX idx_time_enabled ON webgis_layer(time_enabled, tenant_id)',
    'SELECT ''Index idx_time_enabled already exists'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Sample data: Mark a layer as time-enabled (example)
-- UPDATE webgis_layer 
-- SET time_enabled = b'1',
--     time_start = '2020-01-01 00:00:00',
--     time_end = '2024-12-31 23:59:59',
--     time_resolution = 'day',
--     time_dimension_name = 'time'
-- WHERE id = 10 AND tenant_id = 1;
