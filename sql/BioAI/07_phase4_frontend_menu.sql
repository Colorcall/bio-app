-- =====================================================
-- Phase 4 Frontend Menus — Marketplace & Job Monitor
-- =====================================================
-- Adds menu entries for new Phase 4 frontend pages
-- under the Bio AI workflow section.

-- Find the Bio AI workflow parent menu
-- SELECT id, name, parent_id FROM system_menu WHERE path = 'bio-ai/workflow' AND deleted = 0;

-- Use a known parent. If not found, adjust @parent_id manually.
SET @parent_id = (
  SELECT id FROM system_menu 
  WHERE (path = 'bio-ai/workflow' OR name = '工作流管理') 
    AND deleted = 0 
  ORDER BY id DESC LIMIT 1
);

-- Fallback: if no workflow parent exists, create one under Bio AI root
-- This is idempotent via ON DUPLICATE KEY UPDATE

-- 1. Template Marketplace
INSERT INTO system_menu (
    name, permission, type, sort, parent_id,
    path, icon, component, component_name,
    status, visible, keep_alive, always_show,
    creator, create_time, updater, update_time, deleted
) VALUES (
    '模板市场', 'ai:workflow:marketplace', 2, 10,
    COALESCE(@parent_id, 0),
    'workflow/marketplace', 'ep:shop', 'bio-ai/workflow/marketplace', 'BioAiWorkflowMarketplace',
    0, 1, 0, 1,
    '1', NOW(), '1', NOW(), 0
) ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    path = VALUES(path),
    component = VALUES(component),
    update_time = NOW();

-- 2. Job Monitor
INSERT INTO system_menu (
    name, permission, type, sort, parent_id,
    path, icon, component, component_name,
    status, visible, keep_alive, always_show,
    creator, create_time, updater, update_time, deleted
) VALUES (
    '任务监控', 'ai:job:query', 2, 11,
    COALESCE(@parent_id, 0),
    'workflow/jobs', 'ep:timer', 'bio-ai/workflow/jobs', 'BioAiJobMonitor',
    0, 1, 0, 1,
    '1', NOW(), '1', NOW(), 0
) ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    path = VALUES(path),
    component = VALUES(component),
    update_time = NOW();

-- Verify
SELECT id, name, path, component, parent_id, sort
FROM system_menu
WHERE component LIKE 'bio-ai/workflow/%' AND deleted = 0
ORDER BY sort;
