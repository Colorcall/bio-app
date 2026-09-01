-- ============================================================
-- Portal门户模块菜单配置导入脚本
-- ID范围: 5250-5299 (预留50个ID供未来扩展)
-- ============================================================

SET NAMES utf8mb4;

-- 1. Portal主菜单 (ID: 5250)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5250, '网页管理', '', 1, 105, 0, '/website', 'ep:monitor', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE
`name` = VALUES(`name`),
`permission` = VALUES(`permission`),
`type` = VALUES(`type`),
`sort` = VALUES(`sort`),
`parent_id` = VALUES(`parent_id`),
`path` = VALUES(`path`),
`icon` = VALUES(`icon`),
`component` = VALUES(`component`),
`component_name` = VALUES(`component_name`),
`status` = VALUES(`status`),
`visible` = VALUES(`visible`),
`keep_alive` = VALUES(`keep_alive`),
`always_show` = VALUES(`always_show`),
`updater` = VALUES(`updater`),
`update_time` = NOW(),
`deleted` = 0;

-- 2. 新闻管理 (ID: 5251-5255)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5251, '新闻管理', 'portal:news:query', 2, 1, 5250, 'news', 'ep:document', 'website/news/index', 'WebsiteNews', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5252, '新闻查询', 'portal:news:query', 3, 1, 5251, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5253, '新闻创建', 'portal:news:create', 3, 2, 5251, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5254, '新闻更新', 'portal:news:update', 3, 3, 5251, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5255, '新闻删除', 'portal:news:delete', 3, 4, 5251, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE
`name` = VALUES(`name`),
`permission` = VALUES(`permission`),
`type` = VALUES(`type`),
`sort` = VALUES(`sort`),
`parent_id` = VALUES(`parent_id`),
`path` = VALUES(`path`),
`icon` = VALUES(`icon`),
`component` = VALUES(`component`),
`component_name` = VALUES(`component_name`),
`status` = VALUES(`status`),
`visible` = VALUES(`visible`),
`keep_alive` = VALUES(`keep_alive`),
`always_show` = VALUES(`always_show`),
`updater` = VALUES(`updater`),
`update_time` = NOW(),
`deleted` = 0;

-- 3. 网站配置 (ID: 5260-5262)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5260, '网站配置', '', 2, 2, 5250, 'website-config', 'ep:setting', 'portal/websiteConfig/index', 'PortalWebsiteConfig', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5261, '查询网站配置', 'portal:website-config:query', 3, 1, 5260, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5262, '更新网站配置', 'portal:website-config:update', 3, 2, 5260, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE
`name` = VALUES(`name`),
`permission` = VALUES(`permission`),
`type` = VALUES(`type`),
`sort` = VALUES(`sort`),
`parent_id` = VALUES(`parent_id`),
`path` = VALUES(`path`),
`icon` = VALUES(`icon`),
`component` = VALUES(`component`),
`component_name` = VALUES(`component_name`),
`status` = VALUES(`status`),
`visible` = VALUES(`visible`),
`keep_alive` = VALUES(`keep_alive`),
`always_show` = VALUES(`always_show`),
`updater` = VALUES(`updater`),
`update_time` = NOW(),
`deleted` = 0;

-- 4. 轮播图管理 (ID: 5270-5274)
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5270, '轮播图管理', '', 2, 3, 5250, 'carousel', 'ep:picture', 'portal/carousel/index', 'PortalCarousel', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5271, '查询轮播图', 'portal:carousel:query', 3, 1, 5270, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5272, '创建轮播图', 'portal:carousel:create', 3, 2, 5270, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5273, '更新轮播图', 'portal:carousel:update', 3, 3, 5270, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5274, '删除轮播图', 'portal:carousel:delete', 3, 4, 5270, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE
`name` = VALUES(`name`),
`permission` = VALUES(`permission`),
`type` = VALUES(`type`),
`sort` = VALUES(`sort`),
`parent_id` = VALUES(`parent_id`),
`path` = VALUES(`path`),
`icon` = VALUES(`icon`),
`component` = VALUES(`component`),
`component_name` = VALUES(`component_name`),
`status` = VALUES(`status`),
`visible` = VALUES(`visible`),
`keep_alive` = VALUES(`keep_alive`),
`always_show` = VALUES(`always_show`),
`updater` = VALUES(`updater`),
`update_time` = NOW(),
`deleted` = 0;

-- 5. 为超级管理员角色添加Portal模块权限
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
(1, 5250, '1', NOW(), '1', NOW(), 0, 1),
(1, 5251, '1', NOW(), '1', NOW(), 0, 1),
(1, 5252, '1', NOW(), '1', NOW(), 0, 1),
(1, 5253, '1', NOW(), '1', NOW(), 0, 1),
(1, 5254, '1', NOW(), '1', NOW(), 0, 1),
(1, 5255, '1', NOW(), '1', NOW(), 0, 1),
(1, 5260, '1', NOW(), '1', NOW(), 0, 1),
(1, 5261, '1', NOW(), '1', NOW(), 0, 1),
(1, 5262, '1', NOW(), '1', NOW(), 0, 1),
(1, 5270, '1', NOW(), '1', NOW(), 0, 1),
(1, 5271, '1', NOW(), '1', NOW(), 0, 1),
(1, 5272, '1', NOW(), '1', NOW(), 0, 1),
(1, 5273, '1', NOW(), '1', NOW(), 0, 1),
(1, 5274, '1', NOW(), '1', NOW(), 0, 1);

-- 完成提示
SELECT '✅ Portal门户模块菜单配置导入完成！ID范围: 5250-5299' as message;
