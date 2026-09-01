-- ============================================
-- Performance Optimization Indexes
-- Biodiversity System - Phase 2
-- Date: 2026-01-31
-- ============================================

-- 注意: 执行前请先检查索引是否已存在
-- SELECT TABLE_NAME, INDEX_NAME, COLUMN_NAME 
-- FROM information_schema.STATISTICS 
-- WHERE TABLE_SCHEMA = 'ruoyi-vue-pro' 
-- AND TABLE_NAME IN ('bio_animals', 'bio_plants', 'bio_classification', 'webgis_layer', 'plant_monitor_record');

-- ============================================
-- Bio Animals 表索引
-- ============================================

-- 复合索引: 按属ID和显示状态查询 (常用于列表展示)
CREATE INDEX idx_bio_animals_genus_displayed 
ON bio_animals(genus_id, displayed);

-- 复合索引: 按租户和显示状态查询 (多租户场景)
CREATE INDEX idx_bio_animals_tenant_displayed 
ON bio_animals(tenant_id, displayed);

-- 中文名模糊搜索优化
CREATE INDEX idx_bio_animals_chinese_name 
ON bio_animals(chinese_name(100));

-- 拉丁名精确查询
CREATE INDEX idx_bio_animals_latin_name 
ON bio_animals(species_name_latin(100));

-- ============================================
-- Bio Plants 表索引
-- ============================================

-- 复合索引: 按属ID和显示状态查询
CREATE INDEX idx_bio_plants_genus_displayed 
ON bio_plants(genus_id, displayed);

-- 复合索引: 按租户和显示状态查询
CREATE INDEX idx_bio_plants_tenant_displayed 
ON bio_plants(tenant_id, displayed);

-- 中文名模糊搜索优化
CREATE INDEX idx_bio_plants_chinese_name 
ON bio_plants(chinese_name(100));

-- ============================================
-- Bio Classification 表索引 (分类树查询优化)
-- ============================================

-- 复合索引: 父节点和租户 (树形结构查询)
CREATE INDEX idx_bio_classification_parent_tenant 
ON bio_classification(parent_id, tenant_id);

-- 复合索引: 类别和租户 (按类型筛选)
CREATE INDEX idx_bio_classification_category_tenant 
ON bio_classification(category, tenant_id);

-- 名称搜索
CREATE INDEX idx_bio_classification_name 
ON bio_classification(name(100));

-- ============================================
-- WebGIS Layer 表索引
-- ============================================

-- 复合索引: 数据源和可见性 (图层列表查询)
CREATE INDEX idx_webgis_layer_datasource_visible 
ON webgis_layer(datasource_id, visible);

-- 复合索引: 租户和可见性
CREATE INDEX idx_webgis_layer_tenant_visible 
ON webgis_layer(tenant_id, visible);

-- ============================================
-- Plant Monitor Record 表索引 (如果存在)
-- ============================================

-- 复合索引: 站点和日期 (报表查询)
-- CREATE INDEX idx_plant_record_site_date 
-- ON plant_monitor_record(site_id, record_date);

-- 复合索引: 任务和状态
-- CREATE INDEX idx_plant_record_task_status 
-- ON plant_monitor_record(task_id, status);

-- ============================================
-- 验证索引创建
-- ============================================
-- 执行以下SQL查看已创建的索引:
-- SHOW INDEX FROM bio_animals;
-- SHOW INDEX FROM bio_plants;
-- SHOW INDEX FROM bio_classification;
-- SHOW INDEX FROM webgis_layer;
