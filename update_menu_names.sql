-- 更新菜单名称：将"保护区基本信息"改为"环境监测站点"
USE `ruoyi-vue-pro`;

UPDATE `system_menu` SET `name` = '环境监测站点' WHERE `id` = 5201;
UPDATE `system_menu` SET `name` = '信息查询' WHERE `id` = 5202;
UPDATE `system_menu` SET `name` = '信息新增' WHERE `id` = 5203;
UPDATE `system_menu` SET `name` = '信息修改' WHERE `id` = 5204;
UPDATE `system_menu` SET `name` = '信息删除' WHERE `id` = 5205;
UPDATE `system_menu` SET `name` = '信息导入' WHERE `id` = 5206;
UPDATE `system_menu` SET `name` = '信息导出' WHERE `id` = 5207;
