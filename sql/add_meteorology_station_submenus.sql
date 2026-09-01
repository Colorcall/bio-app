SET NAMES utf8mb4;
SET @parent_ecology := 5390;
SET @met_root := (SELECT id FROM system_menu WHERE name='气象监测' AND parent_id=@parent_ecology AND type=1 ORDER BY id DESC LIMIT 1);

-- 抓吉监测站子菜单
INSERT INTO system_menu(name, permission, type, sort, parent_id, path, component, component_name, icon)
SELECT '抓吉监测站','sw:meteorology:zj:list',2,2,@met_root,'meteorology-zj','sw/meteorology/index?stationName=抓吉&stationId=17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9','SwMeteorologyZJ','mdi:cloud-outline'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM system_menu WHERE name='抓吉监测站' AND parent_id=@met_root AND type=2
);

-- 四合监测站子菜单
INSERT INTO system_menu(name, permission, type, sort, parent_id, path, component, component_name, icon)
SELECT '四合监测站','sw:meteorology:sh:list',2,3,@met_root,'meteorology-sh','sw/meteorology/index?stationName=四合&stationId=9d07f2fc-0e11-4666-8c81-94a8e9318846','SwMeteorologySH','mdi:cloud-outline'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM system_menu WHERE name='四合监测站' AND parent_id=@met_root AND type=2
);

SET @zj := (SELECT id FROM system_menu WHERE name='抓吉监测站' AND parent_id=@met_root AND type=2 ORDER BY id DESC LIMIT 1);
SET @sh := (SELECT id FROM system_menu WHERE name='四合监测站' AND parent_id=@met_root AND type=2 ORDER BY id DESC LIMIT 1);

-- 授权给 admin 角色
INSERT IGNORE INTO system_role_menu(role_id, menu_id) VALUES (1, @zj), (1, @sh);

-- 输出检查
SELECT id,name,type,parent_id,path,component,permission FROM system_menu WHERE parent_id=@met_root ORDER BY sort,id;
