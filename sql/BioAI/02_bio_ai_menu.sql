-- =====================================================
-- Bio-AI 模块菜单配置
-- 用于租户套餐授权
-- 创建时间: 2025-12-12
-- 更新时间: 2026-01-08
-- 菜单ID范围: 5300-5350（避免与植物监测5100冲突）
-- =====================================================

SET NAMES utf8mb4;

-- =====================================================
-- 1. 插入生物AI主菜单 (一级目录)
-- =====================================================
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5300, '生物AI', '', 1, 8, 0, '/bio-ai', 'ep:cpu', NULL, NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- =====================================================
-- 2. AI工作台 (二级菜单) - 三栏式统一工作台
-- =====================================================
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5340, 'AI工作台', '', 2, 0, 5300, 'workbench', 'ep:monitor', 'bio-ai/workbench/index', 'BioAiWorkbench', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5341, '工作台使用', 'bio-ai:workbench:use', 3, 1, 5340, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- =====================================================
-- 3. 智能对话分组 - 已移除（功能已整合到 AI工作台）
-- =====================================================
-- 智能对话功能已整合到 AI工作台 (5340)，不再需要独立菜单

-- =====================================================
-- 3. 知识库管理分组 (二级目录)
-- =====================================================
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5310, '知识库管理', '', 1, 1, 5300, 'knowledge', 'ep:collection', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- 知识库子菜单
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5311, '知识库列表', '', 2, 1, 5310, 'list', 'ep:files', 'bio-ai/knowledge/index', 'BioAiKnowledgeList', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5312, '知识库查询', 'bio-ai:knowledge:query', 3, 1, 5311, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5313, '知识库创建', 'bio-ai:knowledge:create', 3, 2, 5311, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5314, '知识库更新', 'bio-ai:knowledge:update', 3, 3, 5311, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5315, '知识库删除', 'bio-ai:knowledge:delete', 3, 4, 5311, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5366, '知识库搜索', '', 2, 2, 5310, 'search', 'ep:search', 'bio-ai/knowledge/search', 'BioAiKnowledgeSearch', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5367, '搜索使用', 'bio-ai:knowledge:search', 3, 1, 5366, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5316, '文档管理', '', 2, 3, 5310, 'documents', 'ep:document', 'bio-ai/knowledge/documents', 'BioAiDocuments', 0, 0, 1, 1, '1', NOW(), '1', NOW(), 0),
(5317, '文档查询', 'bio-ai:document:query', 3, 1, 5316, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5318, '文档上传', 'bio-ai:document:upload', 3, 2, 5316, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5319, '文档删除', 'bio-ai:document:delete', 3, 3, 5316, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- =====================================================
-- 4. 数据对话分组 (二级目录)
-- =====================================================
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5320, '数据对话', '', 1, 2, 5300, 'data-chat', 'ep:coin', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- 数据对话子菜单
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5321, '数据源管理', '', 2, 4, 5320, 'datasources', 'ep:connection', 'bio-ai/data-chat/datasources', 'BioAiDatasources', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5322, '数据源查询', 'bio-ai:datasource:query', 3, 1, 5321, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5323, '数据源创建', 'bio-ai:datasource:create', 3, 2, 5321, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5324, '数据源更新', 'bio-ai:datasource:update', 3, 3, 5321, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5325, '数据源删除', 'bio-ai:datasource:delete', 3, 4, 5321, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5326, '数据问答', '', 2, 2, 5320, 'query', 'ep:data-analysis', 'bio-ai/data-chat/query', 'BioAiDataQuery', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5327, '问答使用', 'bio-ai:data-chat:query', 3, 1, 5326, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5328, 'BI智能分析', '', 2, 3, 5320, 'analyze', 'ep:trend-charts', 'bio-ai/data-chat/analyze', 'BioAiDataAnalyze', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5329, 'BI分析使用', 'bio-ai:data-chat:analyze', 3, 1, 5328, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- =====================================================
-- 5. 数据分析分组 (二级目录)
-- =====================================================
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5342, '数据分析', '', 1, 3, 5300, 'analysis', 'ep:data-analysis', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- 数据分析子菜单
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5343, '快速分析', '', 2, 1, 5342, 'quick', 'ep:lightning', 'bio-ai/analysis/quick', 'BioAiAnalysisQuick', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5344, '分析使用', 'bio-ai:analysis:quick', 3, 1, 5343, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5345, '指标统计', '', 2, 2, 5342, 'metrics', 'ep:data-board', 'bio-ai/analysis/metrics', 'BioAiAnalysisMetrics', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5346, '指标查询', 'bio-ai:analysis:metrics', 3, 1, 5345, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5347, '趋势分析', '', 2, 3, 5342, 'trends', 'ep:trend-charts', 'bio-ai/analysis/trends', 'BioAiAnalysisTrends', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5348, '趋势查询', 'bio-ai:analysis:trends', 3, 1, 5347, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- =====================================================
-- 6. 报告生成分组 (二级目录)
-- =====================================================
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5349, '报告生成', '', 1, 4, 5300, 'report', 'ep:document', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- 报告生成子菜单
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5350, '报告列表', '', 2, 1, 5349, 'list', 'ep:files', 'bio-ai/report/index', 'BioAiReportList', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5351, '报告查询', 'bio-ai:report:query', 3, 1, 5350, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5352, '报告生成', 'bio-ai:report:generate', 3, 2, 5350, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5353, '报告删除', 'bio-ai:report:delete', 3, 3, 5350, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5354, '生成报告', '', 2, 2, 5349, 'generate', 'ep:edit', 'bio-ai/report/generate', 'BioAiReportGenerate', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5355, '报告模板', '', 2, 3, 5349, 'templates', 'ep:notebook', 'bio-ai/report/templates', 'BioAiReportTemplates', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5356, '模板查询', 'bio-ai:report-template:query', 3, 1, 5355, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- =====================================================
-- 7. 工作流管理分组 (二级目录)
-- =====================================================
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5357, '工作流管理', '', 1, 5, 5300, 'workflow', 'ep:share', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- 工作流子菜单
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5358, '工作流列表', '', 2, 1, 5357, 'list', 'ep:list', 'bio-ai/workflow/list', 'BioAiWorkflowList', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5359, '工作流查询', 'bio-ai:workflow:query', 3, 1, 5358, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5360, '工作流创建', 'bio-ai:workflow:create', 3, 2, 5358, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5361, '工作流更新', 'bio-ai:workflow:update', 3, 3, 5358, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5362, '工作流删除', 'bio-ai:workflow:delete', 3, 4, 5358, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5363, '工作流设计', '', 2, 2, 5357, 'designer', 'ep:edit', 'bio-ai/workflow/designer', 'BioAiWorkflowDesigner', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5364, '执行记录', '', 2, 3, 5357, 'executions', 'ep:clock', 'bio-ai/workflow/executions', 'BioAiWorkflowExecutions', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5365, '执行查询', 'bio-ai:workflow-execution:query', 3, 1, 5364, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- =====================================================
-- 8. 模型配置分组 (二级目录)
-- =====================================================
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5330, '模型配置', '', 1, 6, 5300, 'model', 'ep:setting', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

-- 模型配置子菜单
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(5331, 'API密钥', '', 2, 1, 5330, 'api-keys', 'ep:key', 'bio-ai/model/api-keys', 'BioAiApiKeys', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5332, '密钥查询', 'bio-ai:api-key:query', 3, 1, 5331, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5333, '密钥创建', 'bio-ai:api-key:create', 3, 2, 5331, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5334, '密钥更新', 'bio-ai:api-key:update', 3, 3, 5331, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5335, '密钥删除', 'bio-ai:api-key:delete', 3, 4, 5331, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5336, '模型管理', '', 2, 2, 5330, 'list', 'ep:cpu', 'bio-ai/model/index', 'BioAiModelList', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5337, '模型查询', 'bio-ai:model:query', 3, 1, 5336, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5338, '模型配置', 'bio-ai:model:config', 3, 2, 5336, '', '', '', NULL, 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0),
(5339, '参数设置', '', 2, 3, 5330, 'settings', 'ep:operation', 'bio-ai/model/settings', 'BioAiSettings', 0, 1, 1, 1, '1', NOW(), '1', NOW(), 0)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `update_time` = NOW();

SELECT '生物AI模块菜单配置导入完成！菜单ID范围: 5300-5367' as message;

-- =====================================================
-- 9. 清理旧菜单（智能对话 + 旧Bio AI 5100）
-- =====================================================
-- 删除智能对话菜单（已整合到AI工作台）
DELETE FROM `system_role_menu` WHERE `menu_id` IN (5301, 5302, 5303, 5304, 5305, 5306);
DELETE FROM `system_menu` WHERE `id` IN (5301, 5302, 5303, 5304, 5305, 5306);

-- 删除旧的Bio AI菜单 (5100) 及其所有子菜单
DELETE FROM `system_role_menu` WHERE `menu_id` IN (
  SELECT id FROM system_menu WHERE id = 5100 OR parent_id = 5100
);
DELETE FROM `system_menu` WHERE id = 5100 OR parent_id = 5100;

-- =====================================================
-- 10. 为超级管理员角色添加生物AI模块权限
-- =====================================================
INSERT IGNORE INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES
-- 主菜单
(1, 5300, '1', NOW(), '1', NOW(), 0, 1),
-- AI工作台
(1, 5340, '1', NOW(), '1', NOW(), 0, 1),
(1, 5341, '1', NOW(), '1', NOW(), 0, 1),
-- 知识库管理
(1, 5310, '1', NOW(), '1', NOW(), 0, 1),
(1, 5311, '1', NOW(), '1', NOW(), 0, 1),
(1, 5312, '1', NOW(), '1', NOW(), 0, 1),
(1, 5313, '1', NOW(), '1', NOW(), 0, 1),
(1, 5314, '1', NOW(), '1', NOW(), 0, 1),
(1, 5315, '1', NOW(), '1', NOW(), 0, 1),
(1, 5316, '1', NOW(), '1', NOW(), 0, 1),
(1, 5317, '1', NOW(), '1', NOW(), 0, 1),
(1, 5318, '1', NOW(), '1', NOW(), 0, 1),
(1, 5319, '1', NOW(), '1', NOW(), 0, 1),
(1, 5366, '1', NOW(), '1', NOW(), 0, 1),
(1, 5367, '1', NOW(), '1', NOW(), 0, 1),
-- 数据对话
(1, 5320, '1', NOW(), '1', NOW(), 0, 1),
(1, 5321, '1', NOW(), '1', NOW(), 0, 1),
(1, 5322, '1', NOW(), '1', NOW(), 0, 1),
(1, 5323, '1', NOW(), '1', NOW(), 0, 1),
(1, 5324, '1', NOW(), '1', NOW(), 0, 1),
(1, 5325, '1', NOW(), '1', NOW(), 0, 1),
(1, 5326, '1', NOW(), '1', NOW(), 0, 1),
(1, 5327, '1', NOW(), '1', NOW(), 0, 1),
(1, 5328, '1', NOW(), '1', NOW(), 0, 1),
(1, 5329, '1', NOW(), '1', NOW(), 0, 1),
-- 模型配置
(1, 5330, '1', NOW(), '1', NOW(), 0, 1),
(1, 5331, '1', NOW(), '1', NOW(), 0, 1),
(1, 5332, '1', NOW(), '1', NOW(), 0, 1),
(1, 5333, '1', NOW(), '1', NOW(), 0, 1),
(1, 5334, '1', NOW(), '1', NOW(), 0, 1),
(1, 5335, '1', NOW(), '1', NOW(), 0, 1),
(1, 5336, '1', NOW(), '1', NOW(), 0, 1),
(1, 5337, '1', NOW(), '1', NOW(), 0, 1),
(1, 5338, '1', NOW(), '1', NOW(), 0, 1),
(1, 5339, '1', NOW(), '1', NOW(), 0, 1),
-- 数据分析
(1, 5342, '1', NOW(), '1', NOW(), 0, 1),
(1, 5343, '1', NOW(), '1', NOW(), 0, 1),
(1, 5344, '1', NOW(), '1', NOW(), 0, 1),
(1, 5345, '1', NOW(), '1', NOW(), 0, 1),
(1, 5346, '1', NOW(), '1', NOW(), 0, 1),
(1, 5347, '1', NOW(), '1', NOW(), 0, 1),
(1, 5348, '1', NOW(), '1', NOW(), 0, 1),
-- 报告生成
(1, 5349, '1', NOW(), '1', NOW(), 0, 1),
(1, 5350, '1', NOW(), '1', NOW(), 0, 1),
(1, 5351, '1', NOW(), '1', NOW(), 0, 1),
(1, 5352, '1', NOW(), '1', NOW(), 0, 1),
(1, 5353, '1', NOW(), '1', NOW(), 0, 1),
(1, 5354, '1', NOW(), '1', NOW(), 0, 1),
(1, 5355, '1', NOW(), '1', NOW(), 0, 1),
(1, 5356, '1', NOW(), '1', NOW(), 0, 1),
-- 工作流管理
(1, 5357, '1', NOW(), '1', NOW(), 0, 1),
(1, 5358, '1', NOW(), '1', NOW(), 0, 1),
(1, 5359, '1', NOW(), '1', NOW(), 0, 1),
(1, 5360, '1', NOW(), '1', NOW(), 0, 1),
(1, 5361, '1', NOW(), '1', NOW(), 0, 1),
(1, 5362, '1', NOW(), '1', NOW(), 0, 1),
(1, 5363, '1', NOW(), '1', NOW(), 0, 1),
(1, 5364, '1', NOW(), '1', NOW(), 0, 1),
(1, 5365, '1', NOW(), '1', NOW(), 0, 1);
