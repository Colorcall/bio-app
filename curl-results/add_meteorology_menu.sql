SET NAMES utf8mb4;
-- Parent: 生态监测
SET @parent := 5390;

-- 1) 目录菜单：气象监测（与水文/水质并列）
INSERT INTO system_menu(name, permission, type, sort, parent_id, path, icon)
SELECT '气象监测','sw:meteorology:main',1,3,@parent,'met','mdi:weather-partly-cloudy'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM system_menu WHERE name='气象监测' AND parent_id=@parent AND type=1
);

SET @met_root := (
  SELECT id FROM system_menu WHERE name='气象监测' AND parent_id=@parent AND type=1 ORDER BY id DESC LIMIT 1
);

-- 2) 页面菜单：监测记录（组件 sw/meteorology/index）
INSERT INTO system_menu(name, permission, type, sort, parent_id, path, component, component_name, icon)
SELECT '监测记录','sw:meteorology:list',2,1,@met_root,'meteorology','sw/meteorology/index','SwMeteorology','mdi:cloud'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM system_menu WHERE name='监测记录' AND parent_id=@met_root AND type=2
);

SET @met_page := (
  SELECT id FROM system_menu WHERE name='监测记录' AND parent_id=@met_root AND type=2 ORDER BY id DESC LIMIT 1
);

-- 3) 按钮权限
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录查询','sw:meteorology:query',3,1,@met_page FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='sw:meteorology:query' AND parent_id=@met_page);

INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录新增','sw:meteorology:create',3,2,@met_page FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='sw:meteorology:create' AND parent_id=@met_page);

INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录修改','sw:meteorology:update',3,3,@met_page FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='sw:meteorology:update' AND parent_id=@met_page);

INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录删除','sw:meteorology:delete',3,4,@met_page FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='sw:meteorology:delete' AND parent_id=@met_page);

INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录导入','sw:meteorology:import',3,5,@met_page FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='sw:meteorology:import' AND parent_id=@met_page);

INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录导出','sw:meteorology:export',3,6,@met_page FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE permission='sw:meteorology:export' AND parent_id=@met_page);

-- 4) 授权给 admin 角色（role_id=1）
SET @role := 1;
-- 目录 + 页面
INSERT INTO system_role_menu(role_id, menu_id)
SELECT @role, m.id FROM system_menu m
LEFT JOIN system_role_menu rm ON rm.role_id=@role AND rm.menu_id=m.id
WHERE (m.id=@met_root OR m.parent_id=@met_root) AND rm.menu_id IS NULL;
-- 按钮
INSERT INTO system_role_menu(role_id, menu_id)
SELECT @role, m.id FROM system_menu m
LEFT JOIN system_role_menu rm ON rm.role_id=@role AND rm.menu_id=m.id
WHERE m.parent_id=@met_page AND rm.menu_id IS NULL;

-- 输出检查
SELECT id,name,type,parent_id,path,component,permission FROM system_menu WHERE id=@met_root OR parent_id=@met_root OR parent_id=@met_page ORDER BY parent_id,type,sort,id;
SELECT COUNT(*) AS role_grants FROM system_role_menu WHERE role_id=@role AND (menu_id=@met_root OR menu_id IN (SELECT id FROM system_menu WHERE parent_id=@met_root OR parent_id=@met_page));
