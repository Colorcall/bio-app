-- ===========================================================
-- 水质监测多租户站点绑定迁移脚本 v1
-- 执行数据库：ruoyi_vue_pro
-- 说明：
--   1. 对历史记录按 tenant_id + station_name 回填 station_pk_id
--   2. 为站点表增加 (tenant_id, name) 唯一约束，保证跨租户同名不冲突
-- ===========================================================

-- 1. 历史数据回填：按租户+名称精确匹配补齐 station_pk_id
UPDATE env_water_quality_record r
JOIN webgis_environmental_monitoring_station s
  ON s.name      = r.station_name
 AND s.tenant_id = r.tenant_id
 AND s.deleted   = 0
SET r.station_pk_id = s.id
WHERE r.station_pk_id IS NULL;

-- 2. 站点表：同一租户内站点名唯一（跨租户允许重名）
--    先检查是否已存在该约束，不存在时才添加
SET @exist_uk = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME   = 'webgis_environmental_monitoring_station'
      AND INDEX_NAME   = 'uk_tenant_station_name'
);
SET @sql = IF(@exist_uk = 0,
    'ALTER TABLE webgis_environmental_monitoring_station ADD UNIQUE KEY uk_tenant_station_name (tenant_id, name)',
    'SELECT ''uk_tenant_station_name already exists, skipped'' AS info'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 水质记录表：补全复合索引（若不存在）
ALTER TABLE env_water_quality_record
    ADD INDEX IF NOT EXISTS idx_tenant_station  (tenant_id, station_pk_id),
    ADD INDEX IF NOT EXISTS idx_tenant_date     (tenant_id, record_date);
