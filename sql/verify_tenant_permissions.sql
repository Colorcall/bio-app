-- ==========================================
-- 租户权限验证脚本
-- 用于检查新建租户后权限配置是否正确
-- ==========================================

-- 1. 检查租户套餐的菜单覆盖率
SELECT 
    tp.id AS 套餐ID,
    tp.name AS 套餐名称,
    COUNT(DISTINCT m.id) AS 实际菜单数,
    (SELECT COUNT(*) FROM system_menu WHERE status = 0) AS 系统总菜单数,
    ROUND(COUNT(DISTINCT m.id) * 100.0 / (SELECT COUNT(*) FROM system_menu WHERE status = 0), 2) AS 覆盖率
FROM system_tenant_package tp
LEFT JOIN system_menu m ON FIND_IN_SET(m.id, tp.menu_ids) > 0
GROUP BY tp.id, tp.name;

-- 2. 检查特定租户的角色权限
-- 替换 162 为要检查的租户ID
SET @tenant_id = 162;

SELECT 
    CONCAT('租户ID: ', @tenant_id) AS 检查项,
    COUNT(DISTINCT rm.menu_id) AS 已分配菜单数,
    COUNT(DISTINCT CASE WHEN m.type = 2 THEN m.id END) AS 菜单数,
    COUNT(DISTINCT CASE WHEN m.type = 3 THEN m.id END) AS 按钮数
FROM system_role r
JOIN system_role_menu rm ON r.id = rm.role_id
JOIN system_menu m ON rm.menu_id = m.id
WHERE r.tenant_id = @tenant_id AND r.code = 'tenant_admin';

-- 3. 检查自定义模块的权限标识是否匹配
SELECT 
    '植物监测模块' AS 模块,
    COUNT(*) AS 菜单总数,
    COUNT(CASE WHEN permission LIKE 'plant:monitor-record:%' THEN 1 END) AS 正确权限数,
    COUNT(CASE WHEN permission LIKE 'plant:monitor:tree:%' 
               OR permission LIKE 'plant:monitor:shrub:%' 
               OR permission LIKE 'plant:monitor:herb:%' THEN 1 END) AS 错误权限数
FROM system_menu 
WHERE id BETWEEN 5074 AND 5095;

SELECT 
    'WebGIS模块' AS 模块,
    COUNT(*) AS 菜单总数,
    COUNT(CASE WHEN permission IS NOT NULL AND permission != '' THEN 1 END) AS 有权限标识数,
    COUNT(CASE WHEN (permission IS NULL OR permission = '') AND type IN (2,3) THEN 1 END) AS 缺少权限标识数
FROM system_menu 
WHERE id BETWEEN 5054 AND 5073;

-- 4. 检查是否有禁用的自定义模块菜单
SELECT 
    id, name, status, visible
FROM system_menu 
WHERE id >= 5017 AND (status != 0 OR visible != TRUE)
LIMIT 20;

SELECT '✓ 验证完成！' AS 状态;
