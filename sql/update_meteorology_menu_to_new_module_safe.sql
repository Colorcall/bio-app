-- 更新气象监测菜单，指向新的独立气象模块组件
-- 使用主键ID进行更新，避免MySQL安全模式限制

-- 先查询需要更新的菜单ID
SELECT id, name, component, component_name, permission 
FROM system_menu 
WHERE name IN ('抓吉监测站', '四合监测站')
  AND component LIKE '%sw/meteorology%';

-- 方式1：使用子查询更新（推荐）
UPDATE system_menu 
SET component = 'meteorology/station?stationName=抓吉&stationId=17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9',
    component_name = 'MeteorologyZhuaji',
    permission = 'meteorology:zj:list'
WHERE id IN (
    SELECT id FROM (
        SELECT id FROM system_menu 
        WHERE name = '抓吉监测站' 
          AND component LIKE '%sw/meteorology%'
    ) AS temp
);

UPDATE system_menu 
SET component = 'meteorology/station?stationName=四合&stationId=9d07f2fc-0e11-4666-8c81-94a8e9318846',
    component_name = 'MeteorologySihe',
    permission = 'meteorology:sh:list'
WHERE id IN (
    SELECT id FROM (
        SELECT id FROM system_menu 
        WHERE name = '四合监测站' 
          AND component LIKE '%sw/meteorology%'
    ) AS temp
);

-- 验证更新结果
SELECT id, name, component, component_name, permission, path
FROM system_menu 
WHERE name IN ('抓吉监测站', '四合监测站')
ORDER BY sort;
