SET NAMES utf8mb4;
SET @parent_ecology := 5390;
SET @met_root := (SELECT id FROM system_menu WHERE name='气象监测' AND parent_id=@parent_ecology AND type=1 ORDER BY id DESC LIMIT 1);
SET @monitor_all := (SELECT id FROM system_menu WHERE name='监测记录' AND parent_id=@met_root AND type=2 ORDER BY id DESC LIMIT 1);

-- 创建每个站点的按钮权限（若不存在）
SET @zj := (SELECT id FROM system_menu WHERE name='抓吉监测站' AND parent_id=@met_root AND type=2 ORDER BY id DESC LIMIT 1);
SET @sh := (SELECT id FROM system_menu WHERE name='四合监测站' AND parent_id=@met_root AND type=2 ORDER BY id DESC LIMIT 1);

-- 对抓吉
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录查询','sw:meteorology:query',3,1,@zj FROM DUAL WHERE @zj IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@zj AND permission='sw:meteorology:query');
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录新增','sw:meteorology:create',3,2,@zj FROM DUAL WHERE @zj IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@zj AND permission='sw:meteorology:create');
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录修改','sw:meteorology:update',3,3,@zj FROM DUAL WHERE @zj IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@zj AND permission='sw:meteorology:update');
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录删除','sw:meteorology:delete',3,4,@zj FROM DUAL WHERE @zj IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@zj AND permission='sw:meteorology:delete');
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录导入','sw:meteorology:import',3,5,@zj FROM DUAL WHERE @zj IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@zj AND permission='sw:meteorology:import');
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录导出','sw:meteorology:export',3,6,@zj FROM DUAL WHERE @zj IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@zj AND permission='sw:meteorology:export');

-- 对四合
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录查询','sw:meteorology:query',3,1,@sh FROM DUAL WHERE @sh IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@sh AND permission='sw:meteorology:query');
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录新增','sw:meteorology:create',3,2,@sh FROM DUAL WHERE @sh IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@sh AND permission='sw:meteorology:create');
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录修改','sw:meteorology:update',3,3,@sh FROM DUAL WHERE @sh IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@sh AND permission='sw:meteorology:update');
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录删除','sw:meteorology:delete',3,4,@sh FROM DUAL WHERE @sh IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@sh AND permission='sw:meteorology:delete');
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录导入','sw:meteorology:import',3,5,@sh FROM DUAL WHERE @sh IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@sh AND permission='sw:meteorology:import');
INSERT INTO system_menu(name, permission, type, sort, parent_id)
SELECT '记录导出','sw:meteorology:export',3,6,@sh FROM DUAL WHERE @sh IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id=@sh AND permission='sw:meteorology:export');

-- 给 admin 角色授予新按钮权限
INSERT IGNORE INTO system_role_menu(role_id, menu_id)
SELECT 1, id FROM system_menu WHERE parent_id IN (@zj, @sh);

-- 删除监测记录菜单及其按钮
SET @del_ids := (SELECT GROUP_CONCAT(id) FROM system_menu WHERE id=@monitor_all OR parent_id=@monitor_all);
DELETE FROM system_role_menu WHERE menu_id IN (SELECT id FROM system_menu WHERE id=@monitor_all OR parent_id=@monitor_all);
DELETE FROM system_menu WHERE id=@monitor_all OR parent_id=@monitor_all;

-- 输出检查
SELECT id,name,type,parent_id,path,component,permission FROM system_menu WHERE parent_id=@met_root ORDER BY sort,id;
