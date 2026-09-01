-- ============================================================
-- Bio模块菜单配置导入脚本
-- ID范围: 5000-5049 (预留50个ID供未来扩展)
-- ============================================================

-- 1. Bio主菜单 (ID: 5000)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5000, '多样性信息管理', '', 1, 4, 0, '/bio', 'fa:tree', NULL, NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 2. 分类信息管理 (ID: 5001-5007)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5001, '分类信息管理', 'bio:classification:query', 2, 1, 5000, 'taxonomy', 'ep:collection-tag', 'bio/taxonomy/classification/index', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5002, '分类查询', 'bio:classification:query', 3, 1, 5001, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5003, '分类创建', 'bio:classification:create', 3, 2, 5001, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5004, '分类更新', 'bio:classification:update', 3, 3, 5001, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5005, '分类删除', 'bio:classification:delete', 3, 4, 5001, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5006, '分类导出', 'bio:classification:export', 3, 5, 5001, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5007, '分类导入', 'bio:classification:import', 3, 6, 5001, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 3. 植物名录 (ID: 5010-5018)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5010, '植物名录', 'bio:plants:query', 2, 2, 5000, 'species/plant', 'fa:leaf', 'bio/species/plant/index', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5011, '植物查询', 'bio:plants:query', 3, 1, 5010, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5012, '植物创建', 'bio:plants:create', 3, 2, 5010, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5013, '植物更新', 'bio:plants:update', 3, 3, 5010, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5014, '植物删除', 'bio:plants:delete', 3, 4, 5010, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5015, '植物导入', 'bio:plants:import', 3, 5, 5010, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5016, '植物导出', 'bio:plants:export', 3, 6, 5010, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5017, '批量上传图片', 'bio:plants:batch-upload', 3, 7, 5010, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 4. 动物名录 (ID: 5020-5029)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5020, '动物名录', 'bio:animals:query', 2, 3, 5000, 'species/animal', 'fa:paw', 'bio/species/animals/index', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5021, '动物查询', 'bio:animals:query', 3, 1, 5020, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5022, '动物创建', 'bio:animals:create', 3, 2, 5020, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5023, '动物更新', 'bio:animals:update', 3, 3, 5020, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5024, '动物删除', 'bio:animals:delete', 3, 4, 5020, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5025, '动物导入', 'bio:animals:import', 3, 5, 5020, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5026, '动物导出', 'bio:animals:export', 3, 6, 5020, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5027, '批量上传图片', 'bio:animals:batch-upload', 3, 7, 5020, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5028, '批量上传视频', 'bio:animals:batch-upload-video', 3, 8, 5020, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 5. 真菌名录 (ID: 5030-5038)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5030, '真菌名录', 'bio:fungi:query', 2, 4, 5000, 'species/fungi', 'fa:medkit', 'bio/species/fungi/index', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5031, '真菌查询', 'bio:fungi:query', 3, 1, 5030, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5032, '真菌创建', 'bio:fungi:create', 3, 2, 5030, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5033, '真菌更新', 'bio:fungi:update', 3, 3, 5030, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5034, '真菌删除', 'bio:fungi:delete', 3, 4, 5030, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5035, '真菌导入', 'bio:fungi:import', 3, 5, 5030, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5036, '真菌导出', 'bio:fungi:export', 3, 6, 5030, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5037, '批量上传图片', 'bio:fungi:batch-upload', 3, 7, 5030, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0);

-- 6. 为超级管理员角色添加Bio模块权限
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
(1, 5000, '1', NOW(), '1', NOW(), 0, 1),
(1, 5001, '1', NOW(), '1', NOW(), 0, 1),
(1, 5002, '1', NOW(), '1', NOW(), 0, 1),
(1, 5003, '1', NOW(), '1', NOW(), 0, 1),
(1, 5004, '1', NOW(), '1', NOW(), 0, 1),
(1, 5005, '1', NOW(), '1', NOW(), 0, 1),
(1, 5006, '1', NOW(), '1', NOW(), 0, 1),
(1, 5007, '1', NOW(), '1', NOW(), 0, 1),
(1, 5010, '1', NOW(), '1', NOW(), 0, 1),
(1, 5011, '1', NOW(), '1', NOW(), 0, 1),
(1, 5012, '1', NOW(), '1', NOW(), 0, 1),
(1, 5013, '1', NOW(), '1', NOW(), 0, 1),
(1, 5014, '1', NOW(), '1', NOW(), 0, 1),
(1, 5015, '1', NOW(), '1', NOW(), 0, 1),
(1, 5016, '1', NOW(), '1', NOW(), 0, 1),
(1, 5017, '1', NOW(), '1', NOW(), 0, 1),
(1, 5020, '1', NOW(), '1', NOW(), 0, 1),
(1, 5021, '1', NOW(), '1', NOW(), 0, 1),
(1, 5022, '1', NOW(), '1', NOW(), 0, 1),
(1, 5023, '1', NOW(), '1', NOW(), 0, 1),
(1, 5024, '1', NOW(), '1', NOW(), 0, 1),
(1, 5025, '1', NOW(), '1', NOW(), 0, 1),
(1, 5026, '1', NOW(), '1', NOW(), 0, 1),
(1, 5027, '1', NOW(), '1', NOW(), 0, 1),
(1, 5028, '1', NOW(), '1', NOW(), 0, 1),
(1, 5030, '1', NOW(), '1', NOW(), 0, 1),
(1, 5031, '1', NOW(), '1', NOW(), 0, 1),
(1, 5032, '1', NOW(), '1', NOW(), 0, 1),
(1, 5033, '1', NOW(), '1', NOW(), 0, 1),
(1, 5034, '1', NOW(), '1', NOW(), 0, 1),
(1, 5035, '1', NOW(), '1', NOW(), 0, 1),
(1, 5036, '1', NOW(), '1', NOW(), 0, 1),
(1, 5037, '1', NOW(), '1', NOW(), 0, 1);

-- 完成提示
SELECT 'Bio模块菜单配置导入完成！ID范围: 5000-5049' as message;
