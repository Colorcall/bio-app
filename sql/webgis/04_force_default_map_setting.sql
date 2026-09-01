-- 强制设置默认地图设置
-- 作者: Cascade
-- 日期: 2025-05-07

-- 先清除所有默认设置
UPDATE webgis_map_setting SET is_default = 0 WHERE is_default = 1;

-- 获取一个可用的地图设置ID（根据需要替换ID）
SELECT id, name FROM webgis_map_setting WHERE enabled = 1 LIMIT 10;

-- 将指定ID的地图设置设为默认（使用上面查询得到的ID之一）
-- 将下面的104替换为你想要设置为默认的地图设置ID
UPDATE webgis_map_setting SET is_default = 1 WHERE id = 104;

-- 检查是否设置成功
SELECT id, name, is_default FROM webgis_map_setting WHERE id = 104;

-- 确认没有多个默认设置
SELECT COUNT(*) as default_count FROM webgis_map_setting WHERE is_default = 1;
