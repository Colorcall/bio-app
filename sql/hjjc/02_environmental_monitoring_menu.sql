-- ============================================================
-- 环境监测模块菜单配置导入脚本
-- ID范围: 5200-5249 (预留50个ID供未来扩展)
-- ============================================================

SET NAMES utf8mb4;

-- 1. 环境监测管理主菜单 (ID: 5200)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5200, '环境监测管理', 'env:monitor:main', 1, 104, 0, '/env-monitor', 'ep:monitor', '', '', 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0);

-- 2. 监测站点 (ID: 5201-5207)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5201, '监测站点', 'env:station:list', 2, 1, 5200, 'station', 'ep:location', 'env/station/index', 'EnvStation', 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5202, '站点查询', 'env:station:query', 3, 1, 5201, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5203, '站点新增', 'env:station:create', 3, 2, 5201, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5204, '站点修改', 'env:station:update', 3, 3, 5201, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5205, '站点删除', 'env:station:delete', 3, 4, 5201, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5206, '站点导入', 'env:station:import', 3, 5, 5201, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5207, '站点导出', 'env:station:export', 3, 6, 5201, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0);

-- 3. 为超级管理员分配权限
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
(1, 5200, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5201, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5202, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5203, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5204, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5205, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5206, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5207, 'admin', NOW(), 'admin', NOW(), 0, 1);

-- 完成提示
SELECT '✅ 环境监测模块菜单配置导入完成！ID范围: 5200-5249' as message;
