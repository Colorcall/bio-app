-- =============================================
-- 动物监测模块菜单 SQL
-- =============================================

-- 1. 创建父菜单: 动物监测
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, status, visible, keep_alive, always_show, creator, create_time, updater, update_time, deleted)
VALUES ('动物监测', '', 1, 3, 0, '/animal-monitor', 'ep:mouse', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

SET @animalParentId = LAST_INSERT_ID();

-- 2. 创建鸟类监测菜单
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show, creator, create_time, updater, update_time, deleted)
VALUES ('鸟类监测', '', 2, 1, @animalParentId, 'bird', 'ep:chicken', 'animal/bird-monitor/index', 'BirdMonitor', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

SET @birdMenuId = LAST_INSERT_ID();

-- 鸟类监测按钮
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, status, visible, keep_alive, always_show, creator, create_time, updater, update_time, deleted)
VALUES 
('鸟类监测查询', 'animal:bird-monitor:query', 3, 1, @birdMenuId, '', '', '', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
('鸟类监测创建', 'animal:bird-monitor:create', 3, 2, @birdMenuId, '', '', '', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
('鸟类监测更新', 'animal:bird-monitor:update', 3, 3, @birdMenuId, '', '', '', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
('鸟类监测删除', 'animal:bird-monitor:delete', 3, 4, @birdMenuId, '', '', '', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
('鸟类监测导出', 'animal:bird-monitor:export', 3, 5, @birdMenuId, '', '', '', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 3. 创建兽类监测菜单
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show, creator, create_time, updater, update_time, deleted)
VALUES ('兽类监测', '', 2, 2, @animalParentId, 'mammal', 'ep:pear', 'animal/mammal-monitor/index', 'MammalMonitor', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

SET @mammalMenuId = LAST_INSERT_ID();

-- 兽类监测按钮
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, status, visible, keep_alive, always_show, creator, create_time, updater, update_time, deleted)
VALUES 
('兽类监测查询', 'animal:mammal-monitor:query', 3, 1, @mammalMenuId, '', '', '', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
('兽类监测创建', 'animal:mammal-monitor:create', 3, 2, @mammalMenuId, '', '', '', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
('兽类监测更新', 'animal:mammal-monitor:update', 3, 3, @mammalMenuId, '', '', '', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
('兽类监测删除', 'animal:mammal-monitor:delete', 3, 4, @mammalMenuId, '', '', '', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
('兽类监测导出', 'animal:mammal-monitor:export', 3, 5, @mammalMenuId, '', '', '', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- =============================================
-- 角色菜单权限分配 (给超级管理员分配菜单权限)
-- =============================================
-- INSERT INTO system_role_menu (role_id, menu_id, creator, create_time, updater, update_time, deleted, tenant_id)
-- SELECT 1, id, '1', NOW(), '1', NOW(), 0, 1
-- FROM system_menu WHERE name IN ('动物监测', '鸟类监测', '兽类监测') OR permission LIKE 'animal:%';