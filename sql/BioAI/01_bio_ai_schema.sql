-- =====================================================
-- Bio-AI 模块数据库架构
-- 用于生物AI智能分析微服务的数据持久化
-- 创建时间: 2025-12-12
-- =====================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =====================================================
-- 1. API密钥管理表
-- 存储各AI服务商的API密钥配置
-- =====================================================
DROP TABLE IF EXISTS `bio_ai_api_key`;
CREATE TABLE `bio_ai_api_key` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID',
  `provider` varchar(50) NOT NULL COMMENT '服务商: openai/zhipu/dashscope/baidu/moonshot',
  `name` varchar(100) NOT NULL COMMENT '密钥名称',
  `api_key` varchar(500) NOT NULL COMMENT 'API密钥(加密存储)',
  `base_url` varchar(255) DEFAULT NULL COMMENT '自定义API地址',
  `status` varchar(20) NOT NULL DEFAULT 'active' COMMENT '状态: active/inactive/error',
  `available_models` text COMMENT '可用模型列表(JSON数组)',
  `last_verified_at` datetime DEFAULT NULL COMMENT '最后验证时间',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_provider` (`provider`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bio-AI API密钥表';


-- =====================================================
-- 2. 模型配置表
-- 存储各模型的配置参数
-- =====================================================
DROP TABLE IF EXISTS `bio_ai_model_config`;
CREATE TABLE `bio_ai_model_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID',
  `model_id` varchar(100) NOT NULL COMMENT '模型ID',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用: 0-禁用 1-启用',
  `priority` int NOT NULL DEFAULT 0 COMMENT '优先级(数字越小优先级越高)',
  `temperature` decimal(3,2) DEFAULT 0.70 COMMENT '生成温度(0-2)',
  `max_tokens` int DEFAULT 4096 COMMENT '最大生成长度',
  `config_json` text COMMENT '其他配置(JSON)',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_model` (`tenant_id`, `model_id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_model_id` (`model_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bio-AI 模型配置表';


-- =====================================================
-- 3. 知识库表
-- 存储RAG知识库信息
-- =====================================================
DROP TABLE IF EXISTS `bio_ai_knowledge_base`;
CREATE TABLE `bio_ai_knowledge_base` (
  `id` varchar(64) NOT NULL COMMENT '知识库ID(UUID)',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID',
  `name` varchar(100) NOT NULL COMMENT '知识库名称',
  `description` varchar(500) DEFAULT NULL COMMENT '描述',
  `embedding_model` varchar(100) DEFAULT 'text-embedding-v3' COMMENT '嵌入模型',
  `document_count` int NOT NULL DEFAULT 0 COMMENT '文档数量',
  `chunk_count` int NOT NULL DEFAULT 0 COMMENT '分块数量',
  `status` varchar(20) NOT NULL DEFAULT 'ready' COMMENT '状态: ready/processing/error',
  `config_json` text COMMENT '配置(JSON): chunkSize, chunkOverlap, topK, scoreThreshold',
  `created_by` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_name` (`name`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bio-AI 知识库表';


-- =====================================================
-- 4. 文档表
-- 存储知识库中的文档信息
-- =====================================================
DROP TABLE IF EXISTS `bio_ai_document`;
CREATE TABLE `bio_ai_document` (
  `id` varchar(64) NOT NULL COMMENT '文档ID(UUID)',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID',
  `knowledge_base_id` varchar(64) NOT NULL COMMENT '所属知识库ID',
  `filename` varchar(255) NOT NULL COMMENT '文件名',
  `file_type` varchar(20) NOT NULL COMMENT '文件类型: pdf/docx/xlsx/txt/md/csv',
  `file_size` bigint NOT NULL DEFAULT 0 COMMENT '文件大小(字节)',
  `file_path` varchar(500) DEFAULT NULL COMMENT '文件存储路径',
  `status` varchar(20) NOT NULL DEFAULT 'pending' COMMENT '状态: pending/processing/completed/failed',
  `chunk_count` int NOT NULL DEFAULT 0 COMMENT '分块数量',
  `error_message` text COMMENT '错误信息',
  `processed_at` datetime DEFAULT NULL COMMENT '处理完成时间',
  `created_by` bigint DEFAULT NULL COMMENT '创建人ID',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_knowledge_base_id` (`knowledge_base_id`),
  KEY `idx_status` (`status`),
  KEY `idx_file_type` (`file_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bio-AI 文档表';


-- =====================================================
-- 5. 会话表
-- 存储AI对话会话信息
-- =====================================================
DROP TABLE IF EXISTS `bio_ai_conversation`;
CREATE TABLE `bio_ai_conversation` (
  `id` varchar(64) NOT NULL COMMENT '会话ID(UUID)',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID',
  `user_id` bigint DEFAULT NULL COMMENT '用户ID',
  `title` varchar(200) DEFAULT '新对话' COMMENT '会话标题',
  `knowledge_base_id` varchar(64) DEFAULT NULL COMMENT '关联知识库ID',
  `message_count` int NOT NULL DEFAULT 0 COMMENT '消息数量',
  `summary` text DEFAULT NULL COMMENT '会话摘要',
  `last_message_at` datetime DEFAULT NULL COMMENT '最后消息时间',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_knowledge_base_id` (`knowledge_base_id`),
  KEY `idx_update_time` (`update_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bio-AI 会话表';


-- =====================================================
-- 6. 消息表
-- 存储对话中的消息内容
-- =====================================================
DROP TABLE IF EXISTS `bio_ai_message`;
CREATE TABLE `bio_ai_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID',
  `conversation_id` varchar(64) NOT NULL COMMENT '所属会话ID',
  `role` varchar(20) NOT NULL COMMENT '角色: system/user/assistant',
  `content` text NOT NULL COMMENT '消息内容',
  `metadata` text COMMENT '元数据(JSON): sources, usage等',
  `token_count` int DEFAULT NULL COMMENT 'Token数量',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_conversation_id` (`conversation_id`),
  KEY `idx_role` (`role`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bio-AI 消息表';


-- =====================================================
-- 7. 数据源表
-- 存储Text2SQL数据源配置
-- =====================================================
DROP TABLE IF EXISTS `bio_ai_datasource`;
CREATE TABLE `bio_ai_datasource` (
  `id` varchar(64) NOT NULL COMMENT '数据源ID(UUID)',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID',
  `name` varchar(100) NOT NULL COMMENT '数据源名称',
  `type` varchar(20) NOT NULL COMMENT '数据库类型: mysql/postgresql/sqlite',
  `host` varchar(255) NOT NULL COMMENT '主机地址',
  `port` int NOT NULL COMMENT '端口',
  `database_name` varchar(100) NOT NULL COMMENT '数据库名',
  `username` varchar(100) NOT NULL COMMENT '用户名',
  `password` varchar(255) DEFAULT NULL COMMENT '密码(加密存储)',
  `description` varchar(500) DEFAULT NULL COMMENT '描述',
  `charset` varchar(20) DEFAULT 'utf8mb4' COMMENT '字符集',
  `status` varchar(20) NOT NULL DEFAULT 'disconnected' COMMENT '状态: connected/disconnected/error',
  `table_count` int NOT NULL DEFAULT 0 COMMENT '表数量',
  `last_connected_at` datetime DEFAULT NULL COMMENT '最后连接时间',
  `schema_json` text COMMENT '数据库Schema缓存(JSON)',
  `schema_updated_at` datetime DEFAULT NULL COMMENT 'Schema更新时间',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_name` (`name`),
  KEY `idx_type` (`type`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bio-AI 数据源表';


-- =====================================================
-- 8. 分析报告表
-- 存储AI生成的分析报告
-- =====================================================
DROP TABLE IF EXISTS `bio_ai_report`;
CREATE TABLE `bio_ai_report` (
  `id` varchar(64) NOT NULL COMMENT '报告ID(UUID)',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID',
  `user_id` bigint DEFAULT NULL COMMENT '用户ID',
  `title` varchar(200) NOT NULL COMMENT '报告标题',
  `analysis_type` varchar(64) DEFAULT NULL COMMENT '分析类型',
  `type` varchar(50) DEFAULT NULL COMMENT '历史报告类型: species_analysis/survey_report/biodiversity_index',
  `status` varchar(20) NOT NULL DEFAULT 'pending' COMMENT '状态: pending/processing/completed/failed',
  `output_format` varchar(16) DEFAULT NULL COMMENT '输出格式: html/markdown/pdf',
  `request_json` text COMMENT '请求参数(JSON)',
  `request_params` text COMMENT '历史请求参数(JSON)',
  `result_json` text COMMENT '结构化结果数据(JSON)',
  `result_summary` text COMMENT '结果摘要',
  `result_data` text COMMENT '结构化结果数据(JSON)',
  `html_content` longtext COMMENT '完整HTML报告',
  `result_html` longtext COMMENT '历史完整HTML报告',
  `file_path` varchar(1024) DEFAULT NULL COMMENT '导出文件路径',
  `error_message` text COMMENT '错误信息',
  `processing_time_ms` int DEFAULT NULL COMMENT '处理耗时(毫秒)',
  `completed_at` datetime DEFAULT NULL COMMENT '完成时间',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_analysis_type` (`analysis_type`),
  KEY `idx_type` (`type`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bio-AI 分析报告表';


-- =====================================================
-- 9. 查询历史表
-- 存储Text2SQL查询历史
-- =====================================================
DROP TABLE IF EXISTS `bio_ai_query_history`;
CREATE TABLE `bio_ai_query_history` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID',
  `user_id` bigint DEFAULT NULL COMMENT '用户ID',
  `datasource_id` varchar(64) NOT NULL COMMENT '数据源ID',
  `natural_query` text NOT NULL COMMENT '自然语言查询',
  `generated_sql` text COMMENT '生成的SQL',
  `execution_result` text COMMENT '执行结果(JSON)',
  `row_count` int DEFAULT NULL COMMENT '结果行数',
  `execution_time_ms` int DEFAULT NULL COMMENT '执行耗时(毫秒)',
  `status` varchar(20) NOT NULL DEFAULT 'success' COMMENT '状态: success/error',
  `error_message` text COMMENT '错误信息',
  `feedback` tinyint DEFAULT NULL COMMENT '用户反馈: 1-有用 0-无用',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_datasource_id` (`datasource_id`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bio-AI 查询历史表';


-- =====================================================
-- 10. 后台任务表 (Phase 8 新增)
-- 存储异步任务状态
-- =====================================================
DROP TABLE IF EXISTS `bio_ai_job`;
CREATE TABLE `bio_ai_job` (
  `id` varchar(36) NOT NULL COMMENT '任务ID(UUID)',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID',
  `type` varchar(64) NOT NULL COMMENT '任务类型: document_process/report_generate/workflow_execute/knowledge_sync',
  `status` varchar(16) NOT NULL DEFAULT 'pending' COMMENT '状态: pending/running/success/failed/canceled',
  `progress` int NOT NULL DEFAULT 0 COMMENT '进度百分比(0-100)',
  `payload` longtext COMMENT '输入参数(JSON)',
  `result` longtext COMMENT '输出结果(JSON)',
  `error` varchar(500) DEFAULT NULL COMMENT '错误信息',
  `created_by` bigint DEFAULT NULL COMMENT '创建人ID',
  `idempotency_key` varchar(128) DEFAULT NULL COMMENT '幂等Key',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_time` (`tenant_id`, `create_time`),
  KEY `idx_tenant_type_status` (`tenant_id`, `type`, `status`),
  UNIQUE KEY `uk_tenant_idem` (`tenant_id`, `idempotency_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bio-AI 后台任务表';


SET FOREIGN_KEY_CHECKS = 1;

-- 完成提示
SELECT 'Bio-AI 模块数据库架构创建完成！共10张表。' as message;
