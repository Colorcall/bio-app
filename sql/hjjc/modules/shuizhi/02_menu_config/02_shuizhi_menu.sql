-- ============================================================
-- 水质监测模块菜单配置导入脚本
-- ID范围: 5400-5449 (预留50个ID供未来扩展)
-- ============================================================

SET NAMES utf8mb4;

-- 1. 水质监测管理主菜单 (ID: 5400)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5400, '水质监测管理', 'shuizhi:monitor:main', 1, 105, 0, '/shuizhi', 'mdi:water', '', '', 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0);

-- 2. 监测记录 (ID: 5401-5407)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5401, '监测记录', 'shuizhi:water-quality:list', 2, 1, 5400, 'water-quality', 'mdi:water', 'shuizhi/waterquality/index', 'ShuizhiWaterQuality', 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5402, '记录查询', 'shuizhi:water-quality:query', 3, 1, 5401, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5403, '记录新增', 'shuizhi:water-quality:create', 3, 2, 5401, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5404, '记录修改', 'shuizhi:water-quality:update', 3, 3, 5401, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5405, '记录删除', 'shuizhi:water-quality:delete', 3, 4, 5401, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5406, '记录导入', 'shuizhi:water-quality:import', 3, 5, 5401, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
(5407, '记录导出', 'shuizhi:water-quality:export', 3, 6, 5401, '', '', '', NULL, 0, 1, 1, 1, 'admin', NOW(), 'admin', NOW(), 0);

-- 3. 为超级管理员分配权限（tenant_id=1）
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
(1, 5400, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5401, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5402, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5403, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5404, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5405, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5406, 'admin', NOW(), 'admin', NOW(), 0, 1),
(1, 5407, 'admin', NOW(), 'admin', NOW(), 0, 1);

-- 完成提示
SELECT '✅ 水质监测模块菜单配置导入完成！ID范围: 5400-5449' as message;
