-- =====================================================
-- 清理错误的菜单项并重新插入到正确位置
-- =====================================================
-- 删除之前插入到错误位置的菜单项 (parent_id = 2758)

-- 1. 删除错误位置的 Token 用量菜单 (id: 5459, parent_id: 2758)
DELETE FROM system_menu WHERE id = 5459 AND parent_id = 2758;

-- 2. 删除错误位置的预算配置菜单 (id: 5460, parent_id: 2758)
DELETE FROM system_menu WHERE id = 5460 AND parent_id = 2758;

-- 3. 更新已存在的 Token 用量菜单 (id: 5458) 的 sort 顺序
UPDATE system_menu SET sort = 98 WHERE id = 5458;

-- 验证清理结果
SELECT id, name, path, component, parent_id, sort
FROM system_menu 
WHERE (component LIKE '%usage%' OR component LIKE '%budget%') AND deleted = 0
ORDER BY parent_id, sort;
