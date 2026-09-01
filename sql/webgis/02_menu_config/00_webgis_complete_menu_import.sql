-- ============================================================
-- WebGIS模块菜单配置导入脚本
-- ID范围: 5050-5099 (预留50个ID供未来扩展)
-- ============================================================

SET NAMES utf8mb4;

-- 1. WebGIS主菜单 (ID: 5050)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5050, 'WebGIS管理', '', 1, 100, 0, '/webgis', 'ep:map', NULL, NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 2. 地图浏览 (ID: 5051)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5051, '地图浏览', 'webgis:map-view:view', 2, 0, 5050, 'map-view', 'ep:location', 'webgis/mapview/index', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 3. 地图设置 (ID: 5055-5060)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5055, '地图设置', 'webgis:map-setting:list', 2, 1, 5050, 'map-setting', 'ep:aim', 'webgis/map/index', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5056, '地图设置查询', 'webgis:map-setting:query', 3, 1, 5055, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5057, '地图设置创建', 'webgis:map-setting:create', 3, 2, 5055, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5058, '地图设置更新', 'webgis:map-setting:update', 3, 3, 5055, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5059, '地图设置删除', 'webgis:map-setting:delete', 3, 4, 5055, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5060, '默认地图设置', 'webgis:map-setting:default', 3, 5, 5055, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 4. 图层管理 (ID: 5065-5070)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5065, '图层管理', 'webgis:layer:list', 2, 2, 5050, 'layer', 'ep:layers', 'webgis/layer/index', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5066, '图层查询', 'webgis:layer:query', 3, 1, 5065, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5067, '图层新增', 'webgis:layer:create', 3, 2, 5065, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5068, '图层修改', 'webgis:layer:update', 3, 3, 5065, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5069, '图层删除', 'webgis:layer:delete', 3, 4, 5065, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5070, '图层导出', 'webgis:layer:export', 3, 5, 5065, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 5. 数据源管理 (ID: 5075-5080)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5075, '数据源管理', 'webgis:datasource:list', 2, 3, 5050, 'datasource', 'ep:connection', 'webgis/datasource/index', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5076, '数据源查询', 'webgis:datasource:query', 3, 1, 5075, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5077, '数据源新增', 'webgis:datasource:create', 3, 2, 5075, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5078, '数据源修改', 'webgis:datasource:update', 3, 3, 5075, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5079, '数据源删除', 'webgis:datasource:delete', 3, 4, 5075, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5080, '数据源导出', 'webgis:datasource:export', 3, 5, 5075, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 6. 为超级管理员添加权限
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
(1, 5050, '1', NOW(), '1', NOW(), 0, 1),
(1, 5051, '1', NOW(), '1', NOW(), 0, 1),
(1, 5055, '1', NOW(), '1', NOW(), 0, 1),
(1, 5056, '1', NOW(), '1', NOW(), 0, 1),
(1, 5057, '1', NOW(), '1', NOW(), 0, 1),
(1, 5058, '1', NOW(), '1', NOW(), 0, 1),
(1, 5059, '1', NOW(), '1', NOW(), 0, 1),
(1, 5060, '1', NOW(), '1', NOW(), 0, 1),
(1, 5065, '1', NOW(), '1', NOW(), 0, 1),
(1, 5066, '1', NOW(), '1', NOW(), 0, 1),
(1, 5067, '1', NOW(), '1', NOW(), 0, 1),
(1, 5068, '1', NOW(), '1', NOW(), 0, 1),
(1, 5069, '1', NOW(), '1', NOW(), 0, 1),
(1, 5070, '1', NOW(), '1', NOW(), 0, 1),
(1, 5075, '1', NOW(), '1', NOW(), 0, 1),
(1, 5076, '1', NOW(), '1', NOW(), 0, 1),
(1, 5077, '1', NOW(), '1', NOW(), 0, 1),
(1, 5078, '1', NOW(), '1', NOW(), 0, 1),
(1, 5079, '1', NOW(), '1', NOW(), 0, 1),
(1, 5080, '1', NOW(), '1', NOW(), 0, 1);

-- 完成提示
SELECT '✅ WebGIS模块菜单配置导入完成！ID范围: 5050-5099' as message;
