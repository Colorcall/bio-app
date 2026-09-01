-- =============================================
-- 样地管理简化重构：给 plant_monitor_site 增加 type 字段
-- type: 1-乔木层, 2-灌木层, 3-草本层
-- 历史数据 type 默认为 NULL，需要通过编辑界面补录
-- =============================================

ALTER TABLE plant_monitor_site
    ADD COLUMN `type` TINYINT DEFAULT NULL COMMENT '监测类型：1-乔木层 2-灌木层 3-草本层'
    AFTER `code`;
