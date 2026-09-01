-- Step1 清理：仅针对当前租户（tenant_id=1），删除非同步数据
-- 方案：清空两表（后续用外部权威数据全量覆盖），确保前端新增/测试数据全部清除

DELETE FROM shuizhi_water_quality WHERE tenant_id = 1;
DELETE FROM sw_hydrology_record WHERE tenant_id = 1;

-- 验证统计（可选）
SELECT 'water_quality_after' AS t, COUNT(*) AS cnt, MIN(record_date) AS min_dt, MAX(record_date) AS max_dt
FROM shuizhi_water_quality WHERE tenant_id = 1;

SELECT 'hydrology_after' AS t, COUNT(*) AS cnt, MIN(record_date) AS min_dt, MAX(record_date) AS max_dt
FROM sw_hydrology_record WHERE tenant_id = 1;
