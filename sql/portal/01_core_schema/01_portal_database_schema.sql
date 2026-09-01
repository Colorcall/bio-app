-- 门户网站管理模块数据库架构
-- 基于生产环境实际表结构生成
-- 创建时间: 2025-12-11

-- 设置字符集
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ==========================================
-- 门户网站核心表
-- ==========================================

-- 1. 网站配置表
DROP TABLE IF EXISTS `portal_website_config`;
CREATE TABLE `portal_website_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户ID',
  `website_name` varchar(100) NOT NULL COMMENT '网站名称',
  `website_logo` varchar(500) DEFAULT NULL COMMENT '网站Logo URL',
  `website_description` text COMMENT '网站简介',
  `banner_title` varchar(200) DEFAULT NULL COMMENT '首页Banner标题',
  `banner_subtitle` text COMMENT '首页Banner副标题',
  `reserve_intro` text COMMENT '保护区简介（首页展示）',
  `reserve_address` varchar(500) DEFAULT NULL COMMENT '保护区地址',
  `reserve_info_background_image` varchar(500) DEFAULT NULL COMMENT '保护区信息背景图URL',
  `about_content` text COMMENT '关于我们详细内容',
  `about_subtitle` varchar(200) DEFAULT NULL COMMENT '关于页面副标题',
  `about_page_hero_image` varchar(500) DEFAULT NULL COMMENT '关于页面背景图URL',
  `mission` varchar(1000) DEFAULT NULL COMMENT '我们的使命',
  `vision` varchar(1000) DEFAULT NULL COMMENT '我们的愿景',
  `core_values` varchar(1000) DEFAULT NULL COMMENT '我们的价值观',
  `establishment_year` varchar(50) DEFAULT NULL COMMENT '成立年份',
  `footer_intro` text COMMENT 'Footer简介',
  `contact_email` varchar(100) DEFAULT NULL COMMENT '联系邮箱',
  `contact_phone` varchar(50) DEFAULT NULL COMMENT '联系电话',
  `open_hours` varchar(200) DEFAULT NULL COMMENT '开放时间',
  `copyright_text` varchar(200) DEFAULT NULL COMMENT '版权文本',
  
  -- 首页统计卡片1配置（注意：字段名不包含数字后的下划线，以匹配Java驼峰命名转换规则）
  `stat_card1_title` varchar(100) DEFAULT NULL COMMENT '统计卡片1标题',
  `stat_card1_description` varchar(200) DEFAULT NULL COMMENT '统计卡片1描述',
  `stat_card1_icon` varchar(50) DEFAULT NULL COMMENT '统计卡片1图标(leaf/trees/users/shield/bird/rabbit/bug/map-pin/calendar/sprout)',
  `stat_card1_icon_color` varchar(100) DEFAULT NULL COMMENT '统计卡片1图标颜色CSS类',
  `stat_card1_image` varchar(500) DEFAULT NULL COMMENT '统计卡片1背景图URL',
  
  -- 首页统计卡片2配置
  `stat_card2_title` varchar(100) DEFAULT NULL COMMENT '统计卡片2标题',
  `stat_card2_description` varchar(200) DEFAULT NULL COMMENT '统计卡片2描述',
  `stat_card2_icon` varchar(50) DEFAULT NULL COMMENT '统计卡片2图标(leaf/trees/users/shield/bird/rabbit/bug/map-pin/calendar/sprout)',
  `stat_card2_icon_color` varchar(100) DEFAULT NULL COMMENT '统计卡片2图标颜色CSS类',
  `stat_card2_image` varchar(500) DEFAULT NULL COMMENT '统计卡片2背景图URL',
  
  -- 首页统计卡片3配置
  `stat_card3_title` varchar(100) DEFAULT NULL COMMENT '统计卡片3标题',
  `stat_card3_description` varchar(200) DEFAULT NULL COMMENT '统计卡片3描述',
  `stat_card3_icon` varchar(50) DEFAULT NULL COMMENT '统计卡片3图标(leaf/trees/users/shield/bird/rabbit/bug/map-pin/calendar/sprout)',
  `stat_card3_icon_color` varchar(100) DEFAULT NULL COMMENT '统计卡片3图标颜色CSS类',
  `stat_card3_image` varchar(500) DEFAULT NULL COMMENT '统计卡片3背景图URL',
  
  -- 首页统计卡片4配置
  `stat_card4_title` varchar(100) DEFAULT NULL COMMENT '统计卡片4标题',
  `stat_card4_description` varchar(200) DEFAULT NULL COMMENT '统计卡片4描述',
  `stat_card4_icon` varchar(50) DEFAULT NULL COMMENT '统计卡片4图标(leaf/trees/users/shield/bird/rabbit/bug/map-pin/calendar/sprout)',
  `stat_card4_icon_color` varchar(100) DEFAULT NULL COMMENT '统计卡片4图标颜色CSS类',
  `stat_card4_image` varchar(500) DEFAULT NULL COMMENT '统计卡片4背景图URL',
  
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门户网站配置表';

-- 2. 轮播图/统计卡片管理表
DROP TABLE IF EXISTS `portal_carousel`;
CREATE TABLE `portal_carousel` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `type` varchar(50) NOT NULL COMMENT '类型：banner-轮播图,stat-统计卡片',
  `image_url` varchar(500) DEFAULT NULL COMMENT '图片URL',
  `link_url` varchar(500) DEFAULT NULL COMMENT '跳转链接',
  `value` varchar(100) DEFAULT NULL COMMENT '统计值（仅统计卡片使用）',
  `description` varchar(500) DEFAULT NULL COMMENT '描述',
  `icon` varchar(50) DEFAULT NULL COMMENT '图标（仅统计卡片使用）',
  `icon_color` varchar(50) DEFAULT NULL COMMENT '图标颜色（仅统计卡片使用）',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：0-禁用,1-启用',
  `sort` int DEFAULT '0' COMMENT '排序（数字越大越靠前）',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_type` (`type`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='轮播图和统计卡片管理';

-- 3. 新闻管理表
DROP TABLE IF EXISTS `portal_news`;
CREATE TABLE `portal_news` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '新闻ID',
  `title` varchar(200) NOT NULL COMMENT '新闻标题',
  `summary` varchar(500) DEFAULT NULL COMMENT '摘要（用于列表展示）',
  `content` longtext NOT NULL COMMENT '正文内容（HTML格式）',
  `cover_image` varchar(500) DEFAULT NULL COMMENT '封面图片URL',
  `author` varchar(50) DEFAULT NULL COMMENT '作者',
  `publish_date` datetime DEFAULT NULL COMMENT '发布日期',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0-草稿 1-已发布 2-已下架',
  `view_count` int DEFAULT '0' COMMENT '浏览次数',
  `category` varchar(50) DEFAULT NULL COMMENT '分类（保护动态/科研进展/政策法规等）',
  `tags` varchar(200) DEFAULT NULL COMMENT '标签（JSON数组格式）',
  `sort` int DEFAULT '0' COMMENT '排序号（数字越大越靠前）',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_status_publish_date` (`status`,`publish_date` DESC) COMMENT '状态+发布时间索引',
  KEY `idx_category` (`category`) COMMENT '分类索引',
  KEY `idx_create_time` (`create_time` DESC) COMMENT '创建时间索引',
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门户-新闻表';

-- 恢复外键检查
SET FOREIGN_KEY_CHECKS = 1;

-- 完成提示
SELECT '门户网站模块数据库表结构创建完成！' as message;
