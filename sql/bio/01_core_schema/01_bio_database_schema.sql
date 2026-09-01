-- 生物多样性系统数据库架构
-- 基于生产环境实际表结构生成
-- 创建时间: 2025-09-16

-- 设置字符集
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ==========================================
-- 传统分类层次表（已弃用，保留用于兼容）
-- ==========================================

-- 界表
DROP TABLE IF EXISTS `bio_kingdom`;
CREATE TABLE `bio_kingdom` (
  `kingdom_id` int NOT NULL AUTO_INCREMENT,
  `kingdom_name_latin` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `kingdom_name_chinese` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '描述',
  `creator` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`kingdom_id`)
) ENGINE=InnoDB AUTO_INCREMENT=101 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 门表
DROP TABLE IF EXISTS `bio_phylum`;
CREATE TABLE `bio_phylum` (
  `phylum_id` int NOT NULL AUTO_INCREMENT,
  `kingdom_id` int NOT NULL,
  `phylum_name_latin` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `phylum_name_chinese` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '描述',
  `creator` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`phylum_id`),
  KEY `kingdom_id` (`kingdom_id`),
  CONSTRAINT `bio_phylum_ibfk_1` FOREIGN KEY (`kingdom_id`) REFERENCES `bio_kingdom` (`kingdom_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 纲表
DROP TABLE IF EXISTS `bio_class`;
CREATE TABLE `bio_class` (
  `class_id` int NOT NULL AUTO_INCREMENT,
  `phylum_id` int NOT NULL,
  `class_name_latin` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `class_name_chinese` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '描述',
  `creator` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`class_id`),
  KEY `phylum_id` (`phylum_id`),
  CONSTRAINT `bio_class_ibfk_1` FOREIGN KEY (`phylum_id`) REFERENCES `bio_phylum` (`phylum_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 目表
DROP TABLE IF EXISTS `bio_order`;
CREATE TABLE `bio_order` (
  `order_id` int NOT NULL AUTO_INCREMENT,
  `class_id` int NOT NULL,
  `order_name_latin` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `order_name_chinese` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '描述',
  `creator` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`order_id`),
  KEY `class_id` (`class_id`),
  CONSTRAINT `bio_order_ibfk_1` FOREIGN KEY (`class_id`) REFERENCES `bio_class` (`class_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 科表
DROP TABLE IF EXISTS `bio_family`;
CREATE TABLE `bio_family` (
  `family_id` int NOT NULL AUTO_INCREMENT,
  `order_id` int NOT NULL,
  `family_name_latin` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `family_name_chinese` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '描述',
  `creator` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`family_id`),
  KEY `order_id` (`order_id`),
  CONSTRAINT `bio_family_ibfk_1` FOREIGN KEY (`order_id`) REFERENCES `bio_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 属表
DROP TABLE IF EXISTS `bio_genus`;
CREATE TABLE `bio_genus` (
  `genus_id` int NOT NULL AUTO_INCREMENT,
  `family_id` int NOT NULL,
  `genus_name_latin` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `genus_name_chinese` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '描述',
  `creator` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`genus_id`),
  KEY `family_id` (`family_id`),
  CONSTRAINT `bio_genus_ibfk_1` FOREIGN KEY (`family_id`) REFERENCES `bio_family` (`family_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ==========================================
-- 现代分类系统表（实际使用）
-- ==========================================

-- 生物分类信息表（树形结构，实际使用的分类系统）
DROP TABLE IF EXISTS `bio_classification`;
CREATE TABLE `bio_classification` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `parent_id` bigint DEFAULT NULL,
  `name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '分类名称',
  `type` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分类类型',
  `phylum` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '门',
  `clazz` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '纲',
  `order_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '目',
  `family` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '科',
  `genus` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '属',
  `latin` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '拉丁名',
  `sort` int DEFAULT '0' COMMENT '排序',
  `status` int DEFAULT '1' COMMENT '状态',
  `level` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `category` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分类类别',
  `full_path` text COLLATE utf8mb4_unicode_ci COMMENT '完整路径',
  `tenant_id` bigint NOT NULL DEFAULT '1' COMMENT '租户ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `creator` bigint DEFAULT '1' COMMENT '创建者',
  `updater` bigint DEFAULT '1' COMMENT '更新者',
  `deleted` bit(1) DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_level` (`level`),
  KEY `idx_category` (`category`)
) ENGINE=InnoDB AUTO_INCREMENT=2707 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='生物分类信息表';

-- ==========================================
-- 物种数据表
-- ==========================================
-- 植物表
DROP TABLE IF EXISTS `bio_plants`;
CREATE TABLE `bio_plants` (
  `plant_id` int NOT NULL AUTO_INCREMENT,
  `genus_id` bigint NOT NULL COMMENT '属ID，引用bio_classification表',
  `species_name_latin` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '种拉丁名，允许为空',
  `chinese_name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `alias` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `morphology` text COLLATE utf8mb4_unicode_ci,
  `habitat` text COLLATE utf8mb4_unicode_ci,
  `distribution_description` text COLLATE utf8mb4_unicode_ci,
  `usage_info` text COLLATE utf8mb4_unicode_ci,
  `protection_level` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `endangered_level` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '濒危等级',
  `displayed` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否显示',
  `creator_name` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建者姓名',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `community_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '群落图片URL',
  `leaf_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '叶部图片URL',
  `root_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '根部图片URL',
  `stem_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '茎部图片URL',
  `flower_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '花朵图片URL',
  `fruit_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '果实图片URL',
  `whole_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '全株图片URL',
  `notes` text COLLATE utf8mb4_unicode_ci,
  `record_time` datetime DEFAULT NULL COMMENT '记录时间',
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `creator` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '植物图片URL',
  PRIMARY KEY (`plant_id`),
  KEY `bio_plants_classification_fk` (`genus_id`),
  CONSTRAINT `bio_plants_classification_fk` FOREIGN KEY (`genus_id`) REFERENCES `bio_classification` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=244 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 动物表
DROP TABLE IF EXISTS `bio_animals`;
CREATE TABLE `bio_animals` (
  `animal_id` int NOT NULL AUTO_INCREMENT,
  `genus_id` bigint NOT NULL COMMENT '属ID，引用bio_classification表',
  `species_name_latin` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '种拉丁名，允许为空',
  `chinese_name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `alias` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `morphology` text COLLATE utf8mb4_unicode_ci,
  `habitat` text COLLATE utf8mb4_unicode_ci,
  `distribution_description` text COLLATE utf8mb4_unicode_ci,
  `usage_info` text COLLATE utf8mb4_unicode_ci,
  `protection_level` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `endangered_level` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '濒危等级',
  `displayed` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否显示',
  `creator_name` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建者姓名',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `notes` text COLLATE utf8mb4_unicode_ci,
  `record_time` datetime DEFAULT NULL COMMENT '记录时间',
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `creator` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `appearance_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '外观图片URL',
  `head_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '头部图片URL',
  `body_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '身体图片URL',
  `habitat_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '栖息地图片URL',
  `limps_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '四肢图片URL',
  `tail_image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '尾部图片URL',
  `video_urls` varchar(1024) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '视频URL列表，逗号分隔',
  PRIMARY KEY (`animal_id`),
  KEY `bio_animals_classification_fk` (`genus_id`),
  CONSTRAINT `bio_animals_classification_fk` FOREIGN KEY (`genus_id`) REFERENCES `bio_classification` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=1407 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 真菌表
DROP TABLE IF EXISTS `bio_fungi`;
CREATE TABLE `bio_fungi` (
  `fungi_id` int NOT NULL AUTO_INCREMENT,
  `genus_id` bigint NOT NULL COMMENT '属ID，引用bio_classification表',
  `species_name_latin` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '种拉丁名，允许为空',
  `chinese_name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `alias` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `morphology` text COLLATE utf8mb4_unicode_ci,
  `habitat` text COLLATE utf8mb4_unicode_ci,
  `distribution_description` text COLLATE utf8mb4_unicode_ci,
  `usage_info` text COLLATE utf8mb4_unicode_ci,
  `protection_level` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `endangered_level` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '濒危等级',
  `displayed` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否显示',
  `creator_name` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建者姓名',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `notes` text COLLATE utf8mb4_unicode_ci,
  `record_time` datetime DEFAULT NULL COMMENT '记录时间',
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `creator` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `image_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '真菌图片URL',
  PRIMARY KEY (`fungi_id`),
  KEY `bio_fungi_classification_fk` (`genus_id`),
  CONSTRAINT `bio_fungi_classification_fk` FOREIGN KEY (`genus_id`) REFERENCES `bio_classification` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ==========================================
-- 地理分布表
-- ==========================================

-- 植物分布表
DROP TABLE IF EXISTS `bio_plant_distribution`;
CREATE TABLE `bio_plant_distribution` (
  `distribution_id` int NOT NULL AUTO_INCREMENT,
  `plant_id` int NOT NULL,
  `province` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `city` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `county` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `latitude` decimal(10,8) DEFAULT NULL,
  `longitude` decimal(11,8) DEFAULT NULL,
  `count` int DEFAULT NULL,
  `record_date` datetime DEFAULT NULL,
  `recorder` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`distribution_id`),
  KEY `plant_id` (`plant_id`),
  CONSTRAINT `bio_plant_distribution_ibfk_1` FOREIGN KEY (`plant_id`) REFERENCES `bio_plants` (`plant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 动物分布表
DROP TABLE IF EXISTS `bio_animal_distribution`;
CREATE TABLE `bio_animal_distribution` (
  `distribution_id` int NOT NULL AUTO_INCREMENT,
  `animal_id` int NOT NULL,
  `province` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `city` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `county` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `latitude` decimal(10,8) DEFAULT NULL,
  `longitude` decimal(11,8) DEFAULT NULL,
  `count` int DEFAULT NULL,
  `record_date` datetime DEFAULT NULL,
  `recorder` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`distribution_id`),
  KEY `animal_id` (`animal_id`),
  CONSTRAINT `bio_animal_distribution_ibfk_1` FOREIGN KEY (`animal_id`) REFERENCES `bio_animals` (`animal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 真菌分布表
DROP TABLE IF EXISTS `bio_fungi_distribution`;
CREATE TABLE `bio_fungi_distribution` (
  `distribution_id` int NOT NULL AUTO_INCREMENT,
  `fungi_id` int NOT NULL,
  `province` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `city` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `county` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `latitude` decimal(10,8) DEFAULT NULL,
  `longitude` decimal(11,8) DEFAULT NULL,
  `count` int DEFAULT NULL,
  `record_date` datetime DEFAULT NULL,
  `recorder` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`distribution_id`),
  KEY `fungi_id` (`fungi_id`),
  CONSTRAINT `bio_fungi_distribution_ibfk_1` FOREIGN KEY (`fungi_id`) REFERENCES `bio_fungi` (`fungi_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ==========================================
-- 媒体资源表
-- ==========================================

-- 生物图片表
DROP TABLE IF EXISTS `bio_images`;
CREATE TABLE `bio_images` (
  `image_id` int NOT NULL AUTO_INCREMENT,
  `organism_type` enum('plant','animal','fungi') COLLATE utf8mb4_unicode_ci NOT NULL,
  `organism_id` int NOT NULL,
  `image_path` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `capture_date` datetime DEFAULT NULL,
  `upload_date` datetime DEFAULT CURRENT_TIMESTAMP,
  `photographer` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `latitude` decimal(10,8) DEFAULT NULL,
  `longitude` decimal(11,8) DEFAULT NULL,
  `distribution_id` int DEFAULT NULL,
  `distribution_type` enum('plant','animal','fungi') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`image_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 生物视频表
DROP TABLE IF EXISTS `bio_videos`;
CREATE TABLE `bio_videos` (
  `video_id` int NOT NULL AUTO_INCREMENT,
  `organism_type` enum('plant','animal','fungi') COLLATE utf8mb4_unicode_ci NOT NULL,
  `organism_id` int NOT NULL,
  `video_path` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `capture_date` datetime DEFAULT NULL,
  `upload_date` datetime DEFAULT CURRENT_TIMESTAMP,
  `videographer` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `duration` int DEFAULT NULL,
  `latitude` decimal(10,8) DEFAULT NULL,
  `longitude` decimal(11,8) DEFAULT NULL,
  `distribution_id` int DEFAULT NULL,
  `distribution_type` enum('plant','animal','fungi') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tenant_id` bigint DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`video_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;