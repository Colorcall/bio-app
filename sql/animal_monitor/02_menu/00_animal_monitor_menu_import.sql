-- ============================================================
-- 动物监测模块菜单配置导入脚本
-- ID范围: 5150-5199 (预留50个ID供未来扩展)
-- ============================================================

SET NAMES utf8mb4;

-- 1. 动物监测主菜单 (ID: 5150)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5150, '动物监测', '', 1, 3, 0, '/animal-monitor', 'ep:data-analysis', NULL, NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 2. 鸟类监测 (ID: 5151-5157)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5151, '鸟类监测', '', 2, 1, 5150, 'bird', 'fa-solid:dove', 'animal/bird-monitor/index', 'BirdMonitor', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5152, '鸟类监测查询', 'animal:bird-monitor:query', 3, 1, 5151, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5153, '鸟类监测创建', 'animal:bird-monitor:create', 3, 2, 5151, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5154, '鸟类监测更新', 'animal:bird-monitor:update', 3, 3, 5151, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5155, '鸟类监测删除', 'animal:bird-monitor:delete', 3, 4, 5151, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5156, '鸟类监测导出', 'animal:bird-monitor:export', 3, 5, 5151, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5157, '鸟类监测导入', 'animal:bird-monitor:import', 3, 6, 5151, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 3. 兽类监测 (ID: 5160-5166)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5160, '兽类监测', '', 2, 2, 5150, 'mammal', 'fa:paw', 'animal/mammal-monitor/index', 'MammalMonitor', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5161, '兽类监测查询', 'animal:mammal-monitor:query', 3, 1, 5160, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5162, '兽类监测创建', 'animal:mammal-monitor:create', 3, 2, 5160, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5163, '兽类监测更新', 'animal:mammal-monitor:update', 3, 3, 5160, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5164, '兽类监测删除', 'animal:mammal-monitor:delete', 3, 4, 5160, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5165, '兽类监测导出', 'animal:mammal-monitor:export', 3, 5, 5160, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5166, '兽类监测导入', 'animal:mammal-monitor:import', 3, 6, 5160, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 4. 鱼类监测 (ID: 5170-5176)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5170, '鱼类监测', '', 2, 3, 5150, 'fish', 'fa-solid:fish', 'animal/FishSurveyEvent/index', 'FishSurveyEvent', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5171, '鱼类监测查询', 'fish:survey-event:query', 3, 1, 5170, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5172, '鱼类监测创建', 'fish:survey-event:create', 3, 2, 5170, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5173, '鱼类监测更新', 'fish:survey-event:update', 3, 3, 5170, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5174, '鱼类监测删除', 'fish:survey-event:delete', 3, 4, 5170, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5175, '鱼类监测导出', 'fish:survey-event:export', 3, 5, 5170, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5176, '鱼类监测导入', 'fish:survey-event:import', 3, 6, 5170, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 5. 两栖动物监测 (ID: 5180-5186)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5180, '两栖动物监测', '', 2, 4, 5150, 'amphib', 'fa-solid:frog', 'animal/AmphibSurveyEvent/index', 'AmphibSurveyEvent', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5181, '两栖动物监测查询', 'amphib:survey-event:query', 3, 1, 5180, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5182, '两栖动物监测创建', 'amphib:survey-event:create', 3, 2, 5180, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5183, '两栖动物监测更新', 'amphib:survey-event:update', 3, 3, 5180, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5184, '两栖动物监测删除', 'amphib:survey-event:delete', 3, 4, 5180, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5185, '两栖动物监测导出', 'amphib:survey-event:export', 3, 5, 5180, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5186, '两栖动物监测导入', 'amphib:survey-event:import', 3, 6, 5180, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 6. 爬行动物监测 (ID: 5190-5196)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5190, '爬行动物监测', '', 2, 5, 5150, 'reptile', 'fa-solid:dragon', 'animal/ReptileSurveyEvent/index', 'ReptileSurveyEvent', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5191, '爬行动物监测查询', 'reptile:survey-event:query', 3, 1, 5190, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5192, '爬行动物监测创建', 'reptile:survey-event:create', 3, 2, 5190, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5193, '爬行动物监测更新', 'reptile:survey-event:update', 3, 3, 5190, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5194, '爬行动物监测删除', 'reptile:survey-event:delete', 3, 4, 5190, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5195, '爬行动物监测导出', 'reptile:survey-event:export', 3, 5, 5190, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5196, '爬行动物监测导入', 'reptile:survey-event:import', 3, 6, 5190, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 7. 为超级管理员分配权限
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
(1, 5150, '1', NOW(), '1', NOW(), 0, 1),
(1, 5151, '1', NOW(), '1', NOW(), 0, 1),
(1, 5152, '1', NOW(), '1', NOW(), 0, 1),
(1, 5153, '1', NOW(), '1', NOW(), 0, 1),
(1, 5154, '1', NOW(), '1', NOW(), 0, 1),
(1, 5155, '1', NOW(), '1', NOW(), 0, 1),
(1, 5156, '1', NOW(), '1', NOW(), 0, 1),
(1, 5157, '1', NOW(), '1', NOW(), 0, 1),
(1, 5160, '1', NOW(), '1', NOW(), 0, 1),
(1, 5161, '1', NOW(), '1', NOW(), 0, 1),
(1, 5162, '1', NOW(), '1', NOW(), 0, 1),
(1, 5163, '1', NOW(), '1', NOW(), 0, 1),
(1, 5164, '1', NOW(), '1', NOW(), 0, 1),
(1, 5165, '1', NOW(), '1', NOW(), 0, 1),
(1, 5166, '1', NOW(), '1', NOW(), 0, 1),
(1, 5170, '1', NOW(), '1', NOW(), 0, 1),
(1, 5171, '1', NOW(), '1', NOW(), 0, 1),
(1, 5172, '1', NOW(), '1', NOW(), 0, 1),
(1, 5173, '1', NOW(), '1', NOW(), 0, 1),
(1, 5174, '1', NOW(), '1', NOW(), 0, 1),
(1, 5175, '1', NOW(), '1', NOW(), 0, 1),
(1, 5176, '1', NOW(), '1', NOW(), 0, 1),
(1, 5180, '1', NOW(), '1', NOW(), 0, 1),
(1, 5181, '1', NOW(), '1', NOW(), 0, 1),
(1, 5182, '1', NOW(), '1', NOW(), 0, 1),
(1, 5183, '1', NOW(), '1', NOW(), 0, 1),
(1, 5184, '1', NOW(), '1', NOW(), 0, 1),
(1, 5185, '1', NOW(), '1', NOW(), 0, 1),
(1, 5186, '1', NOW(), '1', NOW(), 0, 1),
(1, 5190, '1', NOW(), '1', NOW(), 0, 1),
(1, 5191, '1', NOW(), '1', NOW(), 0, 1),
(1, 5192, '1', NOW(), '1', NOW(), 0, 1),
(1, 5193, '1', NOW(), '1', NOW(), 0, 1),
(1, 5194, '1', NOW(), '1', NOW(), 0, 1),
(1, 5195, '1', NOW(), '1', NOW(), 0, 1),
(1, 5196, '1', NOW(), '1', NOW(), 0, 1);

-- 完成提示
SELECT '✅ 动物监测模块菜单配置导入完成！ID范围: 5150-5199' as message;
