-- ============================================================
-- 植物监测模块 - 样地管理子模块菜单配置导入脚本
-- 挂载到：植物监测（5100）
-- ID 范围：5132-5149, 5127-5128
-- ============================================================

SET NAMES utf8mb4;

-- 1. 样地管理菜单（ID: 5132）
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5132, '样地管理', 'plant:monitor-site:query', 2, 4, 5100, 'site', 'ep:location', 'plant/site/index', 'PlantSiteManagement', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 2. 样地管理 - 样地（monitor-site）权限点（ID: 5133-5138）
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5133, '样地查询',  'plant:monitor-site:query',  3, 1, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5134, '样地新增',  'plant:monitor-site:create', 3, 2, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5135, '样地修改',  'plant:monitor-site:update', 3, 3, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5136, '样地删除',  'plant:monitor-site:delete', 3, 4, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5137, '样地导出',  'plant:monitor-site:export', 3, 5, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5138, '样地导入',  'plant:monitor-site:import', 3, 6, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 3. 样地管理 - 样方（quadrat）权限点（ID: 5139-5144）
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5139, '样方查询',  'plant:quadrat:query',  3, 10, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5140, '样方新增',  'plant:quadrat:create', 3, 11, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5141, '样方修改',  'plant:quadrat:update', 3, 12, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5142, '样方删除',  'plant:quadrat:delete', 3, 13, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5143, '样方导出',  'plant:quadrat:export', 3, 14, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5144, '样方导入',  'plant:quadrat:import', 3, 15, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 4. 样地管理 - 样方物种清单（quadrat-species）权限点（ID: 5145-5149, 5127-5128）
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5145, '物种清单查询',  'plant:quadrat-species:query',  3, 20, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5146, '物种清单新增',  'plant:quadrat-species:create', 3, 21, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5147, '物种清单修改',  'plant:quadrat-species:update', 3, 22, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5148, '物种清单删除',  'plant:quadrat-species:delete', 3, 23, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5149, '物种清单导出',  'plant:quadrat-species:export', 3, 24, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5127, '物种清单导入',  'plant:quadrat-species:import', 3, 25, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5128, '物种清单模板',  'plant:quadrat-species:import', 3, 26, 5132, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 5. 为超级管理员分配权限
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
(1, 5132, '1', NOW(), '1', NOW(), 0, 1),
(1, 5133, '1', NOW(), '1', NOW(), 0, 1),
(1, 5134, '1', NOW(), '1', NOW(), 0, 1),
(1, 5135, '1', NOW(), '1', NOW(), 0, 1),
(1, 5136, '1', NOW(), '1', NOW(), 0, 1),
(1, 5137, '1', NOW(), '1', NOW(), 0, 1),
(1, 5138, '1', NOW(), '1', NOW(), 0, 1),
(1, 5139, '1', NOW(), '1', NOW(), 0, 1),
(1, 5140, '1', NOW(), '1', NOW(), 0, 1),
(1, 5141, '1', NOW(), '1', NOW(), 0, 1),
(1, 5142, '1', NOW(), '1', NOW(), 0, 1),
(1, 5143, '1', NOW(), '1', NOW(), 0, 1),
(1, 5144, '1', NOW(), '1', NOW(), 0, 1),
(1, 5145, '1', NOW(), '1', NOW(), 0, 1),
(1, 5146, '1', NOW(), '1', NOW(), 0, 1),
(1, 5147, '1', NOW(), '1', NOW(), 0, 1),
(1, 5148, '1', NOW(), '1', NOW(), 0, 1),
(1, 5149, '1', NOW(), '1', NOW(), 0, 1),
(1, 5127, '1', NOW(), '1', NOW(), 0, 1),
(1, 5128, '1', NOW(), '1', NOW(), 0, 1);

SELECT '✅ 样地管理菜单配置导入完成！挂载到植物监测(5100)，ID范围: 5127-5128, 5132-5149' as message;
