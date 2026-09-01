-- =====================================================
-- Bio-AI 模块示例数据
-- 提供初始化示例数据用于演示和测试
-- 创建时间: 2025-12-12
-- =====================================================

SET NAMES utf8mb4;

-- =====================================================
-- 1. 示例知识库
-- =====================================================
INSERT INTO `bio_ai_knowledge_base` (`id`, `tenant_id`, `name`, `description`, `embedding_model`, `document_count`, `chunk_count`, `status`, `created_by`, `create_time`, `update_time`, `deleted`) VALUES
('kb-demo-001', 1, '生物多样性知识库', '包含物种分类、生态保护、调查方法等专业知识', 'text-embedding-v3', 0, 0, 'ready', 1, NOW(), NOW(), 0),
('kb-demo-002', 1, '植物识别知识库', '常见植物识别特征、生长习性、分布范围等信息', 'text-embedding-v3', 0, 0, 'ready', 1, NOW(), NOW(), 0)
ON DUPLICATE KEY UPDATE `update_time` = NOW();

-- =====================================================
-- 2. 示例数据源配置
-- =====================================================
INSERT INTO `bio_ai_datasource` (`id`, `tenant_id`, `name`, `type`, `host`, `port`, `database_name`, `username`, `password`, `description`, `status`, `table_count`, `create_time`, `update_time`, `deleted`) VALUES
('ds-demo-001', 1, '生物多样性主库', 'mysql', 'localhost', 3306, 'ruoyi_vue_pro', 'root', '123456', '系统主数据库，包含物种名录、监测记录等数据', 'disconnected', 0, NOW(), NOW(), 0)
ON DUPLICATE KEY UPDATE `update_time` = NOW();

-- =====================================================
-- 3. 示例模型配置
-- =====================================================
INSERT INTO `bio_ai_model_config` (`tenant_id`, `model_id`, `enabled`, `priority`, `temperature`, `max_tokens`, `create_time`, `update_time`, `deleted`) VALUES
(1, 'glm-4-flash', 1, 1, 0.70, 4096, NOW(), NOW(), 0),
(1, 'glm-4', 1, 2, 0.70, 8192, NOW(), NOW(), 0),
(1, 'qwen-turbo', 1, 3, 0.70, 4096, NOW(), NOW(), 0),
(1, 'gpt-3.5-turbo', 1, 4, 0.70, 4096, NOW(), NOW(), 0)
ON DUPLICATE KEY UPDATE `update_time` = NOW();

-- 完成提示
SELECT '生物AI模块示例数据导入完成！' as message;
