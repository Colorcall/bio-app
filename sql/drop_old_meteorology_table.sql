-- 删除旧的气象监测记录表（sw模块使用的表）
-- 执行此脚本前请确保已备份重要数据

DROP TABLE IF EXISTS `qx_meteorology_record`;

-- 说明：
-- 1. 旧表 qx_meteorology_record 是 sw 模块使用的气象数据表
-- 2. 新表 meteorology_record 是独立气象模块使用的表
-- 3. 删除旧表后，将通过新气象模块的同步接口重新获取数据
