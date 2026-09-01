-- ============================================================
-- 植物监测模块菜单配置导入脚本
-- ID范围: 5100-5149 (预留50个ID供未来扩展)
-- ============================================================

SET NAMES utf8mb4;

-- 1. 植物监测主菜单 (ID: 5100)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5100, '植物监测', '', 1, 200, 0, '/plant-monitor', 'ep:data-analysis', NULL, NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 2. 乔木层监测 (ID: 5101-5107)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5101, '乔木层监测', 'plant:monitor-record:query', 2, 1, 5100, 'tree', 'ep:orange', 'plant/monitor/tree/index', 'PlantMonitorTree', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5102, '乔木层查询', 'plant:monitor-record:query', 3, 1, 5101, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5103, '乔木层新增', 'plant:monitor-record:create', 3, 2, 5101, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5104, '乔木层修改', 'plant:monitor-record:update', 3, 3, 5101, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5105, '乔木层删除', 'plant:monitor-record:delete', 3, 4, 5101, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5106, '乔木层导出', 'plant:monitor-record:export', 3, 5, 5101, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5107, '乔木层导入', 'plant:monitor-record:import', 3, 6, 5101, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 3. 灌木层监测 (ID: 5110-5116)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5110, '灌木层监测', 'plant:monitor-record:query', 2, 2, 5100, 'shrub', 'ep:watermelon', 'plant/monitor/shrub/index', 'PlantMonitorShrub', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5111, '灌木层查询', 'plant:monitor-record:query', 3, 1, 5110, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5112, '灌木层新增', 'plant:monitor-record:create', 3, 2, 5110, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5113, '灌木层修改', 'plant:monitor-record:update', 3, 3, 5110, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5114, '灌木层删除', 'plant:monitor-record:delete', 3, 4, 5110, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5115, '灌木层导出', 'plant:monitor-record:export', 3, 5, 5110, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5116, '灌木层导入', 'plant:monitor-record:import', 3, 6, 5110, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 4. 草本层监测 (ID: 5120-5126)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5120, '草本层监测', 'plant:monitor-record:query', 2, 3, 5100, 'herb', 'ep:cherry', 'plant/monitor/herb/index', 'PlantMonitorHerb', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5121, '草本层查询', 'plant:monitor-record:query', 3, 1, 5120, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5122, '草本层新增', 'plant:monitor-record:create', 3, 2, 5120, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5123, '草本层修改', 'plant:monitor-record:update', 3, 3, 5120, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5124, '草本层删除', 'plant:monitor-record:delete', 3, 4, 5120, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5125, '草本层导出', 'plant:monitor-record:export', 3, 5, 5120, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5126, '草本层导入', 'plant:monitor-record:import', 3, 6, 5120, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 5. 为超级管理员分配权限
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
(1, 5100, '1', NOW(), '1', NOW(), 0, 1),
(1, 5101, '1', NOW(), '1', NOW(), 0, 1),
(1, 5102, '1', NOW(), '1', NOW(), 0, 1),
(1, 5103, '1', NOW(), '1', NOW(), 0, 1),
(1, 5104, '1', NOW(), '1', NOW(), 0, 1),
(1, 5105, '1', NOW(), '1', NOW(), 0, 1),
(1, 5106, '1', NOW(), '1', NOW(), 0, 1),
(1, 5107, '1', NOW(), '1', NOW(), 0, 1),
(1, 5110, '1', NOW(), '1', NOW(), 0, 1),
(1, 5111, '1', NOW(), '1', NOW(), 0, 1),
(1, 5112, '1', NOW(), '1', NOW(), 0, 1),
(1, 5113, '1', NOW(), '1', NOW(), 0, 1),
(1, 5114, '1', NOW(), '1', NOW(), 0, 1),
(1, 5115, '1', NOW(), '1', NOW(), 0, 1),
(1, 5116, '1', NOW(), '1', NOW(), 0, 1),
(1, 5120, '1', NOW(), '1', NOW(), 0, 1),
(1, 5121, '1', NOW(), '1', NOW(), 0, 1),
(1, 5122, '1', NOW(), '1', NOW(), 0, 1),
(1, 5123, '1', NOW(), '1', NOW(), 0, 1),
(1, 5124, '1', NOW(), '1', NOW(), 0, 1),
(1, 5125, '1', NOW(), '1', NOW(), 0, 1),
(1, 5126, '1', NOW(), '1', NOW(), 0, 1);

-- 完成提示
SELECT '✅ 植物监测模块菜单配置导入完成！ID范围: 5100-5149' as message;
