-- =====================================================
-- Wiki 知识百科模块菜单配置
-- 创建时间: 2026-04-16
-- 菜单ID范围: 5370-5380
-- =====================================================

SET NAMES utf8mb4;

-- =====================================================
-- 1. Wiki 知识百科分组 (二级目录)
-- =====================================================
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5370, '知识百科', '', 1, 7, 5300, 'wiki', 'ep:reading', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- =====================================================
-- 2. Wiki 子菜单
-- =====================================================
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
-- Wiki 首页/管理
(5371, '百科管理', '', 2, 1, 5370, 'index', 'ep:notebook', 'bio-ai/wiki/index', 'BioAiWikiIndex', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5372, '百科查询', 'bio-ai:wiki:query', 3, 1, 5371, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5373, '百科创建', 'bio-ai:wiki:create', 3, 2, 5371, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5374, '百科更新', 'bio-ai:wiki:update', 3, 3, 5371, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5375, '百科删除', 'bio-ai:wiki:delete', 3, 4, 5371, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
-- Wiki 维护
(5376, '百科维护', '', 2, 2, 5370, 'maintenance', 'ep:tools', 'bio-ai/wiki/maintenance', 'BioAiWikiMaintenance', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5377, '维护执行', 'bio-ai:wiki:maintenance', 3, 1, 5376, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

SELECT 'Wiki知识百科菜单配置导入完成！菜单ID范围: 5370-5377' as message;

-- =====================================================
-- 3. 为超级管理员角色添加Wiki模块权限
-- =====================================================
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
-- Wiki 主菜单
(1, 5370, '1', NOW(), '1', NOW(), 0, 1),
-- 百科管理
(1, 5371, '1', NOW(), '1', NOW(), 0, 1),
(1, 5372, '1', NOW(), '1', NOW(), 0, 1),
(1, 5373, '1', NOW(), '1', NOW(), 0, 1),
(1, 5374, '1', NOW(), '1', NOW(), 0, 1),
(1, 5375, '1', NOW(), '1', NOW(), 0, 1),
-- 百科维护
(1, 5376, '1', NOW(), '1', NOW(), 0, 1),
(1, 5377, '1', NOW(), '1', NOW(), 0, 1);

SELECT 'Wiki知识百科权限已分配给超级管理员' as message;
