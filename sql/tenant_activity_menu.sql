-- 租户活动看板菜单（仅超管可见，挂在租户管理下）
-- 先查租户管理菜单的ID（一般为系统管理下的子菜单）
-- 假设租户管理菜单ID：可通过以下语句查到实际ID再替换

-- 1. 查找租户管理菜单ID（用于设置父级）
SELECT id, name, parent_id FROM system_menu WHERE name = '租户管理';

-- 2. 插入「租户活动看板」菜单（parent_id 请替换为上面查到的租户管理菜单ID）
--    建议放在系统管理(parent_id=1)下的「租户管理」子菜单同级
INSERT INTO `system_menu` (
    `name`, `permission`, `type`, `sort`, `parent_id`,
    `path`, `icon`, `component`, `status`,
    `visible`, `keep_alive`, `always_show`,
    `creator`, `updater`, `create_time`, `update_time`, `deleted`
) VALUES (
    '租户活动看板',     -- 菜单名称
    'system:tenant:query',  -- 权限标识（复用租户查询权限，超管专属）
    2,                -- 类型：2=菜单
    99,               -- 排序（放到最后）
    (SELECT id FROM (SELECT id FROM system_menu WHERE name = '租户管理' AND deleted = 0 LIMIT 1) AS t),
    'tenant-activity',  -- 路由path
    'ep:monitor',       -- 图标
    'system/tenantActivity/index',  -- 前端组件路径
    0,                -- 状态：0=开启
    1,                -- 是否可见：1=显示
    1,                -- 是否缓存
    0,                -- 是否总是显示
    '1', '1', NOW(), NOW(), 0
);

-- 3. 验证插入结果
SELECT id, name, permission, path, component FROM system_menu WHERE name = '租户活动看板';
