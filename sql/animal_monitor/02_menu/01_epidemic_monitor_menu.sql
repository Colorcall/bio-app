-- 疫源疫病监测 (Parent under 5150)
INSERT IGNORE INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5200, '疫源疫病监测', '', 2, 6, 5150, 'epidemic', 'fa-solid:virus', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0');

-- 监测站 (Sub-menu of 5200)
INSERT IGNORE INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5201, '监测站管理', '', 2, 1, 5200, 'station', 'fa-solid:hospital', 'animal/epidemicstation/index', 'EpidemicStation', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'),
(5202, '监测站查询', 'animal:epidemic-station:query', 3, 1, 5201, '', '', '', NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'),
(5203, '监测站创建', 'animal:epidemic-station:create', 3, 2, 5201, '', '', '', NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'),
(5204, '监测站更新', 'animal:epidemic-station:update', 3, 3, 5201, '', '', '', NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'),
(5205, '监测站删除', 'animal:epidemic-station:delete', 3, 4, 5201, '', '', '', NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'),
(5206, '监测站导出', 'animal:epidemic-station:export', 3, 5, 5201, '', '', '', NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0');

-- 监测记录 (Sub-menu of 5200)
INSERT IGNORE INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5210, '监测记录', '', 2, 2, 5200, 'record', 'fa-solid:clipboard-list', 'animal/epidemicrecord/index', 'EpidemicRecord', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'),
(5211, '监测记录查询', 'animal:epidemic-record:query', 3, 1, 5210, '', '', '', NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'),
(5212, '监测记录创建', 'animal:epidemic-record:create', 3, 2, 5210, '', '', '', NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'),
(5213, '监测记录更新', 'animal:epidemic-record:update', 3, 3, 5210, '', '', '', NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'),
(5214, '监测记录删除', 'animal:epidemic-record:delete', 3, 4, 5210, '', '', '', NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'),
(5215, '监测记录导出', 'animal:epidemic-record:export', 3, 5, 5210, '', '', '', NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0');

-- 为超级管理员分配权限 (role_id = 1)
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
(1, 5200, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5201, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5202, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5203, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5204, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5205, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5206, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5210, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5211, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5212, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5213, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5214, '1', NOW(), '1', NOW(), b'0', 1),
(1, 5215, '1', NOW(), '1', NOW(), b'0', 1);
