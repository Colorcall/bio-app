-- 步骤1：先查询需要更新的菜单，记录下ID
SELECT id, name, component, component_name, permission 
FROM system_menu 
WHERE name IN ('抓吉监测站', '四合监测站')
ORDER BY name;

-- 步骤2：根据上面查询到的ID，手动替换下面的 <抓吉ID> 和 <四合ID>，然后执行更新

-- 更新抓吉监测站（请替换 <抓吉ID> 为实际的ID值）
-- UPDATE system_menu 
-- SET component = 'meteorology/station?stationName=抓吉&stationId=17b3e303-47e2-4fc2-9e98-9b2c7e89dbb9',
--     component_name = 'MeteorologyZhuaji',
--     permission = 'meteorology:zj:list'
-- WHERE id = <抓吉ID>;

-- 更新四合监测站（请替换 <四合ID> 为实际的ID值）
-- UPDATE system_menu 
-- SET component = 'meteorology/station?stationName=四合&stationId=9d07f2fc-0e11-4666-8c81-94a8e9318846',
--     component_name = 'MeteorologySihe',
--     permission = 'meteorology:sh:list'
-- WHERE id = <四合ID>;

-- 步骤3：验证更新结果
-- SELECT id, name, component, component_name, permission, path
-- FROM system_menu 
-- WHERE name IN ('抓吉监测站', '四合监测站')
-- ORDER BY sort;
