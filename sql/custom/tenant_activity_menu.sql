-- 租户活动看板菜单项
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES (5000, '租户活动看板', '', 2, 10, 1224, 'tenant-activity', 'ep:monitor', 'system/tenantActivity/index', 'TenantActivityDashboard', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0');

-- 租户活动看板查询权限 (按钮级权限)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES (5001, '租户活动查询', 'system:tenant-activity:query', 3, 1, 5000, '', '', '', NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0');
