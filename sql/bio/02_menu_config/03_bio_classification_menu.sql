-- 创建分类信息管理模块的菜单和权限

-- 使用路径获取生物多样性主菜单ID（更稳健，避免名称变更影响）
SET NAMES utf8mb4;
SET @bioParentId = (
  SELECT `id` FROM `system_menu`
  WHERE `path` = '/bio' AND `parent_id` = 0 AND `deleted` = 0
  LIMIT 1
);

-- 兼容老数据：如果没有 /bio 父菜单，可在初始化主工程时创建。此处仅在存在时继续。

-- 菜单项：分类信息管理
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '分类信息管理', 'bio:classification:list', 2, 1, @bioParentId, 'classification', 'ep:list', 'bio/taxonomy/classification/index', 'BioClassificationIndex', 0, b'1', b'0', b'1', 'admin', now(), 'admin', now(), b'0'
FROM DUAL
WHERE @bioParentId IS NOT NULL AND NOT EXISTS (
  SELECT 1 FROM `system_menu`
  WHERE `parent_id` = @bioParentId AND `component` = 'bio/taxonomy/classification/index' AND `deleted` = 0
);

-- 获取分类信息管理菜单ID
SET @classificationMenuId = (
  SELECT `id` FROM `system_menu`
  WHERE `parent_id` = @bioParentId AND `component` = 'bio/taxonomy/classification/index' AND `deleted` = 0
  LIMIT 1
);

-- 按钮权限：分类信息查询
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '分类信息查询', 'bio:classification:query', 3, 1, @classificationMenuId, '', '', '', 0, 1, 1, 1, 'admin', now(), 'admin', now(), 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'bio:classification:query' AND `deleted` = 0);

-- 按钮权限：分类信息创建
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '分类信息创建', 'bio:classification:create', 3, 2, @classificationMenuId, '', '', '', 0, 1, 1, 1, 'admin', now(), 'admin', now(), 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'bio:classification:create' AND `deleted` = 0);

-- 按钮权限：分类信息更新
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '分类信息更新', 'bio:classification:update', 3, 3, @classificationMenuId, '', '', '', 0, 1, 1, 1, 'admin', now(), 'admin', now(), 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'bio:classification:update' AND `deleted` = 0);

-- 按钮权限：分类信息删除
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '分类信息删除', 'bio:classification:delete', 3, 4, @classificationMenuId, '', '', '', 0, 1, 1, 1, 'admin', now(), 'admin', now(), 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'bio:classification:delete' AND `deleted` = 0);

-- 按钮权限：分类信息导出
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '分类信息导出', 'bio:classification:export', 3, 5, @classificationMenuId, '', '', '', 0, 1, 1, 1, 'admin', now(), 'admin', now(), 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'bio:classification:export' AND `deleted` = 0);

-- 按钮权限：分类信息导入
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '分类信息导入', 'bio:classification:import', 3, 6, @classificationMenuId, '', '', '', 0, 1, 1, 1, 'admin', now(), 'admin', now(), 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'bio:classification:import' AND `deleted` = 0);

-- 菜单项：植物名录（指向现有前端：src/views/bio/species/plant/index.vue）
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '植物名录', 'bio:plants:list', 2, 2, @bioParentId, 'plant', 'ep:apple', 'bio/species/plant/index', 'BioPlantIndex', 0, b'1', b'0', b'1', 'admin', now(), 'admin', now(), b'0'
FROM DUAL
WHERE @bioParentId IS NOT NULL AND NOT EXISTS (
  SELECT 1 FROM `system_menu`
  WHERE `parent_id` = @bioParentId AND `component` = 'bio/species/plant/index' AND `deleted` = 0
);

-- 菜单项：动物名录（指向现有前端：src/views/bio/species/animals/index.vue）
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '动物名录', 'bio:animals:list', 2, 3, @bioParentId, 'animal', 'ep:chicken', 'bio/species/animals/index', 'BioAnimalIndex', 0, b'1', b'0', b'1', 'admin', now(), 'admin', now(), b'0'
FROM DUAL
WHERE @bioParentId IS NOT NULL AND NOT EXISTS (
  SELECT 1 FROM `system_menu`
  WHERE `parent_id` = @bioParentId AND `component` = 'bio/species/animals/index' AND `deleted` = 0
);

-- 角色绑定：将上述菜单绑定到角色 1（super_admin）与 2（common）
INSERT INTO `system_role_menu` (`role_id`, `menu_id`)
SELECT r.id, m.id
FROM `system_role` r
JOIN `system_menu` m ON m.`id` IN (
  SELECT id FROM system_menu WHERE parent_id = @bioParentId AND component IN (
    'bio/taxonomy/classification/index','bio/species/plant/index','bio/species/animal/index'
  ) AND deleted = 0
)
WHERE r.id IN (1, 2)
  AND NOT EXISTS (
    SELECT 1 FROM `system_role_menu` rm WHERE rm.`role_id` = r.`id` AND rm.`menu_id` = m.`id`
  );
