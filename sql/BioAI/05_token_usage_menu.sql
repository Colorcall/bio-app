-- =====================================================
-- Token 用量统计 & 预算配置菜单 (Phase 2 — Task 2.8)
-- =====================================================
-- 在 生物AI > 模型配置 菜单下添加 Token 用量统计和预算配置页面
-- 父菜单: 模型配置 (id: 5330)

-- 查找父菜单 ID (可选验证)
-- SELECT id, name, parent_id FROM system_menu WHERE id = 5330;

SET @parent_menu_id = 5330;

-- 1. 插入 Token 用量菜单项
INSERT INTO system_menu (
    name, permission, type, sort, parent_id, 
    path, icon, component, component_name, 
    status, visible, keep_alive, always_show,
    creator, create_time, updater, update_time, deleted
) VALUES (
    'Token 用量', 'ai:usage:query', 2, 98, 
    @parent_menu_id,
    'usage', 'ep:data-analysis', 'ai/usage/index', 'AiTokenUsage',
    0, 1, 1, 1,
    '1', NOW(), '1', NOW(), 0
) ON DUPLICATE KEY UPDATE 
    name = VALUES(name),
    path = VALUES(path),
    component = VALUES(component),
    update_time = NOW();

-- 2. 插入预算配置菜单项
INSERT INTO system_menu (
    name, permission, type, sort, parent_id, 
    path, icon, component, component_name, 
    status, visible, keep_alive, always_show,
    creator, create_time, updater, update_time, deleted
) VALUES (
    '预算配置', 'ai:budget:manage', 2, 99, 
    @parent_menu_id,
    'budget', 'ep:setting', 'ai/usage/budget', 'AiBudgetManagement',
    0, 1, 1, 1,
    '1', NOW(), '1', NOW(), 0
) ON DUPLICATE KEY UPDATE 
    name = VALUES(name),
    path = VALUES(path),
    component = VALUES(component),
    update_time = NOW();

-- 如果上面的父菜单查询不到，可以手动指定 parent_id:
-- 例如: parent_id = 2740 (需要根据实际数据库中的 AI 菜单 ID 调整)

-- 验证插入
SELECT id, name, path, component, parent_id, sort
FROM system_menu 
WHERE (component LIKE '%usage%' OR component LIKE '%budget%') AND deleted = 0
ORDER BY sort;
