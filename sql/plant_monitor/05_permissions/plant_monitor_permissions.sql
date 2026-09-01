-- =====================================================
-- 植物监测模块权限配置脚本
-- Date: 2025-12-05
-- Description: 添加植物监测模块的统一权限菜单
--              解决Controller与Menu权限字符串不匹配的问题
-- =====================================================

USE `ruoyi_vue_pro`;

-- 问题说明:
-- Controller使用: plant:monitor-record:query
-- 原有菜单使用: plant:monitor:tree:query, plant:monitor:shrub:query, plant:monitor:herb:query
-- 需要添加统一的 plant:monitor-record:* 权限

-- Add unified plant monitor record permission menus under 植物监测(通过名称查找 parent_id，避免写死 ID)
SET @PLANT_MONITOR_MENU_ID := (SELECT id FROM system_menu WHERE name = '植物监测' AND type = 1 LIMIT 1);

INSERT IGNORE INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show, creator, create_time, updater, update_time, deleted)
VALUES 
('监测记录查询', 'plant:monitor-record:query', 3, 1, @PLANT_MONITOR_MENU_ID, '', '', '', '', 0, 0, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
('监测记录创建', 'plant:monitor-record:create', 3, 2, @PLANT_MONITOR_MENU_ID, '', '', '', '', 0, 0, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
('监测记录更新', 'plant:monitor-record:update', 3, 3, @PLANT_MONITOR_MENU_ID, '', '', '', '', 0, 0, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
('监测记录删除', 'plant:monitor-record:delete', 3, 4, @PLANT_MONITOR_MENU_ID, '', '', '', '', 0, 0, 1, 1, 'admin', NOW(), 'admin', NOW(), 0),
('监测记录导出', 'plant:monitor-record:export', 3, 5, @PLANT_MONITOR_MENU_ID, '', '', '', '', 0, 0, 1, 1, 'admin', NOW(), 'admin', NOW(), 0);

-- Grant to super admin (role 1)
INSERT IGNORE INTO system_role_menu (role_id, menu_id, tenant_id, creator, updater)
SELECT 1, id, 0, 'admin', 'admin'
FROM system_menu
WHERE permission IN ('plant:monitor-record:query', 'plant:monitor-record:create', 'plant:monitor-record:update', 'plant:monitor-record:delete', 'plant:monitor-record:export');

-- Note: For new tenants, also grant these menus to their tenant admin role:
-- INSERT IGNORE INTO system_role_menu (role_id, menu_id, tenant_id, creator, updater)
-- SELECT <TENANT_ROLE_ID>, id, <TENANT_ID>, 'admin', 'admin'
-- FROM system_menu
-- WHERE permission IN ('plant:monitor-record:query', 'plant:monitor-record:create', 'plant:monitor-record:update', 'plant:monitor-record:delete', 'plant:monitor-record:export');

-- Verify
SELECT id, name, permission FROM system_menu
WHERE permission IN ('plant:monitor-record:query', 'plant:monitor-record:create', 'plant:monitor-record:update', 'plant:monitor-record:delete', 'plant:monitor-record:export');

SELECT '植物监测权限配置完成!' as result;
