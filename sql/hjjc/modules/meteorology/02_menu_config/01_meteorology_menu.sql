SET NAMES utf8mb4;

-- ============================================================
-- 气象监测模块 - 菜单配置
-- ============================================================

-- 获取"生态监测"父菜单ID（如果存在）
SET @parent_ecology := (
  SELECT id FROM system_menu 
  WHERE name='生态监测' AND type=1 AND deleted=0 
  ORDER BY id DESC LIMIT 1
);

-- 如果"生态监测"不存在，使用根菜单（parent_id=0）
SET @parent := IFNULL(@parent_ecology, 0);

-- ----------------------------
-- 1. 气象监测目录菜单
-- ----------------------------
INSERT INTO system_menu(
  name, permission, type, sort, parent_id, path, icon, component, component_name,
  status, visible, keep_alive, always_show, 
  creator, create_time, updater, update_time, deleted
)
SELECT 
  '气象监测', 'meteorology:main', 1, 3, @parent, 'meteorology', 'mdi:weather-partly-cloudy', '', '',
  0, 1, 1, 1,
  'admin', NOW(), 'admin', NOW(), 0
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM system_menu 
  WHERE name='气象监测' AND parent_id=@parent AND type=1 AND deleted=0
);

-- 获取气象监测目录ID
SET @met_root := (
  SELECT id FROM system_menu 
  WHERE name='气象监测' AND parent_id=@parent AND type=1 AND deleted=0 
  ORDER BY id DESC LIMIT 1
);

-- ----------------------------
-- 2. 气象监测总览页面
-- ----------------------------
INSERT INTO system_menu(
  name, permission, type, sort, parent_id, path, component, component_name, icon,
  status, visible, keep_alive, always_show,
  creator, create_time, updater, update_time, deleted
)
SELECT 
  '气象监测总览', 'meteorology:all:list', 2, 1, @met_root, 'all', 'meteorology/all/index', 'MetAll', 'mdi:view-dashboard',
  0, 1, 1, 0,
  'admin', NOW(), 'admin', NOW(), 0
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM system_menu 
  WHERE name='气象监测总览' AND parent_id=@met_root AND type=2 AND deleted=0
);

SET @met_all_page := (
  SELECT id FROM system_menu 
  WHERE name='气象监测总览' AND parent_id=@met_root AND type=2 AND deleted=0 
  ORDER BY id DESC LIMIT 1
);

-- ----------------------------
-- 3. 抓吉站监测页面
-- ----------------------------
INSERT INTO system_menu(
  name, permission, type, sort, parent_id, path, component, component_name, icon,
  status, visible, keep_alive, always_show,
  creator, create_time, updater, update_time, deleted
)
SELECT 
  '抓吉站监测', 'meteorology:zhuaji:list', 2, 2, @met_root, 'zhuaji', 'meteorology/zhuaji/index', 'MetZhuaji', 'mdi:weather-cloudy',
  0, 1, 1, 0,
  'admin', NOW(), 'admin', NOW(), 0
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM system_menu 
  WHERE name='抓吉站监测' AND parent_id=@met_root AND type=2 AND deleted=0
);

SET @met_zhuaji_page := (
  SELECT id FROM system_menu 
  WHERE name='抓吉站监测' AND parent_id=@met_root AND type=2 AND deleted=0 
  ORDER BY id DESC LIMIT 1
);

-- ----------------------------
-- 4. 四合站监测页面
-- ----------------------------
INSERT INTO system_menu(
  name, permission, type, sort, parent_id, path, component, component_name, icon,
  status, visible, keep_alive, always_show,
  creator, create_time, updater, update_time, deleted
)
SELECT 
  '四合站监测', 'meteorology:sihe:list', 2, 3, @met_root, 'sihe', 'meteorology/sihe/index', 'MetSihe', 'mdi:weather-rainy',
  0, 1, 1, 0,
  'admin', NOW(), 'admin', NOW(), 0
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM system_menu 
  WHERE name='四合站监测' AND parent_id=@met_root AND type=2 AND deleted=0
);

SET @met_sihe_page := (
  SELECT id FROM system_menu 
  WHERE name='四合站监测' AND parent_id=@met_root AND type=2 AND deleted=0 
  ORDER BY id DESC LIMIT 1
);

-- ----------------------------
-- 5. 按钮权限（通用）
-- ----------------------------
-- 查询权限
INSERT INTO system_menu(name, permission, type, sort, parent_id, status, visible, creator, create_time, updater, update_time, deleted)
SELECT '记录查询', 'meteorology:record:query', 3, 1, @met_all_page, 0, 1, 'admin', NOW(), 'admin', NOW(), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='meteorology:record:query' AND parent_id=@met_all_page AND deleted=0);

INSERT INTO system_menu(name, permission, type, sort, parent_id, status, visible, creator, create_time, updater, update_time, deleted)
SELECT '记录查询', 'meteorology:record:query', 3, 1, @met_zhuaji_page, 0, 1, 'admin', NOW(), 'admin', NOW(), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='meteorology:record:query' AND parent_id=@met_zhuaji_page AND deleted=0);

INSERT INTO system_menu(name, permission, type, sort, parent_id, status, visible, creator, create_time, updater, update_time, deleted)
SELECT '记录查询', 'meteorology:record:query', 3, 1, @met_sihe_page, 0, 1, 'admin', NOW(), 'admin', NOW(), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='meteorology:record:query' AND parent_id=@met_sihe_page AND deleted=0);

-- 导出权限
INSERT INTO system_menu(name, permission, type, sort, parent_id, status, visible, creator, create_time, updater, update_time, deleted)
SELECT '记录导出', 'meteorology:record:export', 3, 2, @met_all_page, 0, 1, 'admin', NOW(), 'admin', NOW(), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='meteorology:record:export' AND parent_id=@met_all_page AND deleted=0);

INSERT INTO system_menu(name, permission, type, sort, parent_id, status, visible, creator, create_time, updater, update_time, deleted)
SELECT '记录导出', 'meteorology:record:export', 3, 2, @met_zhuaji_page, 0, 1, 'admin', NOW(), 'admin', NOW(), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='meteorology:record:export' AND parent_id=@met_zhuaji_page AND deleted=0);

INSERT INTO system_menu(name, permission, type, sort, parent_id, status, visible, creator, create_time, updater, update_time, deleted)
SELECT '记录导出', 'meteorology:record:export', 3, 2, @met_sihe_page, 0, 1, 'admin', NOW(), 'admin', NOW(), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='meteorology:record:export' AND parent_id=@met_sihe_page AND deleted=0);

-- 同步权限
INSERT INTO system_menu(name, permission, type, sort, parent_id, status, visible, creator, create_time, updater, update_time, deleted)
SELECT '数据同步', 'meteorology:record:sync', 3, 3, @met_zhuaji_page, 0, 1, 'admin', NOW(), 'admin', NOW(), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='meteorology:record:sync' AND parent_id=@met_zhuaji_page AND deleted=0);

INSERT INTO system_menu(name, permission, type, sort, parent_id, status, visible, creator, create_time, updater, update_time, deleted)
SELECT '数据同步', 'meteorology:record:sync', 3, 3, @met_sihe_page, 0, 1, 'admin', NOW(), 'admin', NOW(), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='meteorology:record:sync' AND parent_id=@met_sihe_page AND deleted=0);

-- ----------------------------
-- 6. 授权给管理员角色
-- ----------------------------
-- 给admin角色（role_id=1）授予所有气象监测菜单权限
INSERT IGNORE INTO system_role_menu(role_id, menu_id, creator, create_time, updater, update_time, deleted, tenant_id)
SELECT 1, m.id, 'admin', NOW(), 'admin', NOW(), 0, 1
FROM system_menu m
WHERE (
  m.id = @met_root 
  OR m.parent_id = @met_root
  OR m.parent_id = @met_all_page
  OR m.parent_id = @met_zhuaji_page
  OR m.parent_id = @met_sihe_page
) AND m.deleted = 0;

-- ----------------------------
-- 7. 验证结果
-- ----------------------------
SELECT 
    m.id,
    m.name,
    m.type,
    CASE m.type 
        WHEN 1 THEN '目录'
        WHEN 2 THEN '菜单'
        WHEN 3 THEN '按钮'
    END AS type_name,
    m.parent_id,
    p.name AS parent_name,
    m.path,
    m.component,
    m.permission,
    m.sort,
    m.visible,
    m.status
FROM system_menu m
LEFT JOIN system_menu p ON m.parent_id = p.id
WHERE m.deleted = 0 
  AND (
    m.id = @met_root 
    OR m.parent_id = @met_root
    OR m.parent_id IN (@met_all_page, @met_zhuaji_page, @met_sihe_page)
  )
ORDER BY m.parent_id, m.type, m.sort;

-- 完成提示
SELECT CONCAT('✅ 气象监测菜单配置完成！气象监测目录ID: ', @met_root) AS result;
