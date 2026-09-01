-- ============================================================
-- 鸟巢监测模块菜单配置导入脚本
-- ID范围: 5210-5217
-- ============================================================

SET NAMES utf8mb4;

-- 1. 鸟巢监测菜单 (ID: 5210, 父菜单: 5150 动物监测)
REPLACE INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5210, '鸟巢监测', '', 2, 6, 5150, 'bird-nest', 'fa-solid:home', 'animal/bird-nest/index', 'BirdNest', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5211, '鸟巢监测查询', 'animal:bird-nest:query', 3, 1, 5210, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5212, '鸟巢监测创建', 'animal:bird-nest:create', 3, 2, 5210, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5213, '鸟巢监测更新', 'animal:bird-nest:update', 3, 3, 5210, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5214, '鸟巢监测删除', 'animal:bird-nest:delete', 3, 4, 5210, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5215, '鸟巢监测导出', 'animal:bird-nest:export', 3, 5, 5210, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5216, '鸟巢监测导入', 'animal:bird-nest:import', 3, 6, 5210, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 2. 为超级管理员分配权限
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
(1, 5210, '1', NOW(), '1', NOW(), 0, 1),
(1, 5211, '1', NOW(), '1', NOW(), 0, 1),
(1, 5212, '1', NOW(), '1', NOW(), 0, 1),
(1, 5213, '1', NOW(), '1', NOW(), 0, 1),
(1, 5214, '1', NOW(), '1', NOW(), 0, 1),
(1, 5215, '1', NOW(), '1', NOW(), 0, 1),
(1, 5216, '1', NOW(), '1', NOW(), 0, 1);

SELECT '✅ 鸟巢监测模块菜单配置导入完成！ID范围: 5210-5216' as message;
