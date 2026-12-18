-- ============================================================
-- 鸟巢精细化监测：鸟巢档案 + 单巢监测记录
-- 在原 animal_bird_nest（年度地点汇总）基础上，新增两张明细表：
--   1. animal_nest         鸟巢档案（一巢一档，跨年度持久身份）
--   2. animal_nest_record  单巢监测记录（一巢一次/一年一条观测）
-- 年度地点汇总 animal_bird_nest 由这两张表自动聚合生成。
-- ============================================================

SET NAMES utf8mb4;

-- 1. 鸟巢档案表
CREATE TABLE IF NOT EXISTS `animal_nest` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `nest_code` varchar(64) NOT NULL COMMENT '巢编号(地点内唯一,如 ZJ-001)',
  `location` varchar(100) NOT NULL COMMENT '地点/监测点',
  `nest_type` varchar(16) DEFAULT NULL COMMENT '巢类型(字典 animal_nest_type)',
  `longitude` decimal(10,6) DEFAULT NULL COMMENT '经度',
  `latitude` decimal(10,6) DEFAULT NULL COMMENT '纬度',
  `support_type` varchar(16) DEFAULT NULL COMMENT '依托物(字典 animal_nest_support)',
  `height` decimal(6,1) DEFAULT NULL COMMENT '巢距地高度(m)',
  `install_date` date DEFAULT NULL COMMENT '人工巢搭建日期',
  `status` varchar(16) DEFAULT NULL COMMENT '巢况(字典 animal_nest_status)',
  `first_found_year` int DEFAULT NULL COMMENT '首次发现年度',
  `attachment_urls` varchar(2000) DEFAULT NULL COMMENT '巢址照片/附件',
  `notes` varchar(500) DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户ID',
  PRIMARY KEY (`id`),
  KEY `idx_location` (`location`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='鸟巢档案表';

-- 2. 单巢监测记录表
CREATE TABLE IF NOT EXISTS `animal_nest_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `nest_id` bigint NOT NULL COMMENT '所属鸟巢档案ID(animal_nest.id)',
  `task_id` bigint DEFAULT NULL COMMENT '东方白鹳调查任务ID',
  `task_code` varchar(100) DEFAULT NULL COMMENT '东方白鹳调查任务编号',
  `monitor_year` int NOT NULL COMMENT '监测年度',
  `monitor_date` date DEFAULT NULL COMMENT '监测日期',
  `season` varchar(16) DEFAULT NULL COMMENT '季节(breeding-繁殖季,winter-冬季)',
  `is_occupied` bit(1) DEFAULT b'0' COMMENT '是否营巢(占用)',
  `species` varchar(100) DEFAULT NULL COMMENT '繁殖鸟种',
  `egg_count` int DEFAULT '0' COMMENT '产卵数',
  `chick_count` int DEFAULT '0' COMMENT '幼鸟/孵化数',
  `fledge_count` int DEFAULT '0' COMMENT '出飞数',
  `breeding_result` varchar(16) DEFAULT NULL COMMENT '繁殖结果(字典 animal_breeding_result)',
  `observer` varchar(64) DEFAULT NULL COMMENT '监测人',
  `attachment_urls` varchar(2000) DEFAULT NULL COMMENT '附件(照片/视频)',
  `notes` varchar(500) DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户ID',
  PRIMARY KEY (`id`),
  KEY `idx_nest_id` (`nest_id`),
  KEY `idx_year` (`monitor_year`),
  UNIQUE KEY `uk_tenant_task` (`tenant_id`, `task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='单巢监测记录表';
