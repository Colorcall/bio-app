-- 更新气象监测菜单，指向新的独立气象模块组件
-- 执行时间：2026-01-21

-- 更新抓吉监测站菜单
UPDATE system_menu 
SET component = 'meteorology/station?stationName=抓吉&stationId=17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9',
    component_name = 'MeteorologyZhuaji',
    permission = 'meteorology:zj:list'
WHERE name = '抓吉监测站' 
  AND component LIKE '%sw/meteorology%';

-- 更新四合监测站菜单
UPDATE system_menu 
SET component = 'meteorology/station?stationName=四合&stationId=9d07f2fc-0e11-4666-8c81-94a8e9318846',
    component_name = 'MeteorologySihe',
    permission = 'meteorology:sh:list'
WHERE name = '四合监测站' 
  AND component LIKE '%sw/meteorology%';

-- 验证更新结果
SELECT id, name, component, component_name, permission, path
FROM system_menu 
WHERE name IN ('抓吉监测站', '四合监测站')
ORDER BY sort;
