-- ============================================================
-- 水文监测模块菜单配置导入脚本
-- ID范围: 5450-5499 (预留50个ID供未来扩展)
-- ============================================================

SET NAMES utf8mb4;

-- 1. 水文监测管理主菜单 (ID: 5450)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5450, '水文监测管理', 'sw:monitor:main', 1, 106, 0, '/sw', 'mdi:water', '', '', 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0);

-- 2. 监测记录 (ID: 5451-5457)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5451, '监测记录', 'sw:hydrology:list', 2, 1, 5450, 'hydrology', 'mdi:water', 'sw/hydrology/index', 'SwHydrology', 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5452, '记录查询', 'sw:hydrology:query', 3, 1, 5451, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5453, '记录新增', 'sw:hydrology:create', 3, 2, 5451, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5454, '记录修改', 'sw:hydrology:update', 3, 3, 5451, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5455, '记录删除', 'sw:hydrology:delete', 3, 4, 5451, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5456, '记录导入', 'sw:hydrology:import', 3, 5, 5451, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5457, '记录导出', 'sw:hydrology:export', 3, 6, 5451, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0);

-- 3. 为超级管理员分配权限（tenant_id=1）
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
(1, 5450, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5451, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5452, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5453, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5454, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5455, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5456, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5457, 'admin', NOW(), 'admin', NOW(), 0, 1);

-- 完成提示
SELECT '✅ 水文监测模块菜单配置导入完成！ID范围: 5450-5499' as message;
