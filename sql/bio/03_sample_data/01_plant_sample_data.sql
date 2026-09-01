-- 植物样本数据
-- 创建时间: 2026-01-08
-- 说明: 为bio_plants表提供示例数据，包含完整的分类层次

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

USE `ruoyi-vue-pro`;

-- ==========================================
-- 1. 插入分类层次数据（界、门、纲、目、科、属）
-- ==========================================

-- 插入植物界
INSERT INTO `bio_kingdom` (`kingdom_id`, `kingdom_name_latin`, `kingdom_name_chinese`, `tenant_id`, `description`) 
VALUES (1, 'Plantae', '植物界', 1, '所有植物的总称');

-- 插入被子植物门
INSERT INTO `bio_phylum` (`phylum_id`, `kingdom_id`, `phylum_name_latin`, `phylum_name_chinese`, `tenant_id`, `description`)
VALUES (1, 1, 'Angiospermae', '被子植物门', 1, '有花植物');

-- 插入双子叶植物纲
INSERT INTO `bio_class` (`class_id`, `phylum_id`, `class_name_latin`, `class_name_chinese`, `tenant_id`, `description`)
VALUES (1, 1, 'Dicotyledoneae', '双子叶植物纲', 1, '种子具有两片子叶的植物');

-- 插入蔷薇目
INSERT INTO `bio_order` (`order_id`, `class_id`, `order_name_latin`, `order_name_chinese`, `tenant_id`, `description`)
VALUES (1, 1, 'Rosales', '蔷薇目', 1, '包括蔷薇科等多个科的植物');

-- 插入壳斗目
INSERT INTO `bio_order` (`order_id`, `class_id`, `order_name_latin`, `order_name_chinese`, `tenant_id`, `description`)
VALUES (2, 1, 'Fagales', '壳斗目', 1, '包括壳斗科、桦木科等');

-- 插入蔷薇科
INSERT INTO `bio_family` (`family_id`, `order_id`, `family_name_latin`, `family_name_chinese`, `tenant_id`, `description`)
VALUES (1, 1, 'Rosaceae', '蔷薇科', 1, '重要的经济植物科');

-- 插入壳斗科
INSERT INTO `bio_family` (`family_id`, `order_id`, `family_name_latin`, `family_name_chinese`, `tenant_id`, `description`)
VALUES (2, 2, 'Fagaceae', '壳斗科', 1, '包括栎属、栗属等');

-- 插入属
INSERT INTO `bio_genus` (`genus_id`, `family_id`, `genus_name_latin`, `genus_name_chinese`, `tenant_id`, `description`)
VALUES 
(1, 1, 'Rosa', '蔷薇属', 1, '蔷薇科的代表属'),
(2, 1, 'Prunus', '李属', 1, '包括樱花、桃、梅等'),
(3, 2, 'Quercus', '栎属', 1, '橡树、栎树等'),
(4, 2, 'Castanea', '栗属', 1, '板栗等');

-- ==========================================
-- 2. 插入植物物种数据
-- ==========================================

INSERT INTO `bio_plants` (
    `genus_id`, 
    `species_name_latin`, 
    `chinese_name`, 
    `alias`, 
    `morphology`, 
    `habitat`, 
    `distribution_description`, 
    `usage_info`, 
    `protection_level`, 
    `endangered_level`, 
    `displayed`, 
    `creator_name`, 
    `remark`, 
    `tenant_id`, 
    `creator`, 
    `create_time`
) VALUES 
-- 蔷薇属植物
(1, 'Rosa chinensis', '月季', '月月红、长春花', 
'常绿或半常绿灌木，高1-2米。小枝粗壮，圆柱形，近无毛，有短粗的钩状皮刺。叶长5-11厘米，小叶3-5片，宽卵形至卵状长圆形。花单生或2-3朵，直径5-10厘米，花瓣重瓣至半重瓣，红色、粉红色至白色，微有香气。', 
'喜阳光充足、通风良好的环境，耐寒、耐旱，适应性强', 
'原产中国，现广泛栽培于世界各地', 
'观赏价值极高，是世界著名的观赏花卉；花可提取香精；根、叶、花均可入药', 
'无危', '无危', 1, 'admin', '中国十大名花之一', 1, '1', NOW()),

(1, 'Rosa rugosa', '玫瑰', '刺玫花、徘徊花', 
'落叶灌木，高1-2米。枝条密生绒毛和刺。小叶5-9片，椭圆形或椭圆状倒卵形。花单生或数朵聚生，紫红色或白色，有浓郁香气。果实扁球形，红色。', 
'喜阳光，耐寒，耐旱，耐瘠薄，适应性强', 
'原产中国华北、西北及朝鲜、日本，现各地广泛栽培', 
'花可提取玫瑰精油，是名贵的香料；花蕾可入药，有理气活血功效；果实富含维生素C', 
'无危', '无危', 1, 'admin', '重要的香料植物', 1, '1', NOW()),

-- 李属植物
(2, 'Prunus persica', '桃', '桃树', 
'落叶小乔木，高3-8米。树皮暗红褐色。叶披针形至倒卵状披针形，长7-15厘米。花单生，粉红色至红色，直径2.5-3.5厘米。果实球形或扁球形，表面有短柔毛。', 
'喜光，耐旱，不耐水湿，喜温暖气候', 
'原产中国，现世界各地广泛栽培', 
'果实营养丰富，可鲜食或加工；花可观赏；种仁（桃仁）入药，有活血化瘀功效', 
'无危', '无危', 1, 'admin', '中国重要的果树之一', 1, '1', NOW()),

(2, 'Prunus mume', '梅', '梅花、春梅', 
'落叶小乔木，高4-10米。小枝绿色，光滑无毛。叶卵形或椭圆形，长4-8厘米。花单生或有时2朵同生，白色至粉红色，有香气。果实近球形，黄色或绿白色。', 
'喜温暖气候，耐寒性强，喜光，耐旱', 
'原产中国西南部，现各地广泛栽培', 
'花可观赏，是中国传统名花；果实可加工成话梅、梅干等；花蕾入药，有解郁和中功效', 
'无危', '无危', 1, 'admin', '中国十大名花之一，岁寒三友之一', 1, '1', NOW()),

(2, 'Prunus serrulata', '樱花', '东京樱花、日本樱花', 
'落叶乔木，高4-16米。树皮灰色，有横纹。叶椭圆卵形或倒卵形，长5-12厘米。花序伞形总状，花白色或粉红色，直径3-3.5厘米。', 
'喜光，喜温暖湿润气候，耐寒性较强', 
'原产中国长江流域和日本，现世界各地广泛栽培', 
'观赏价值极高，是世界著名的观赏花木；花可食用，制作樱花茶、樱花饼等', 
'无危', '无危', 1, 'admin', '日本国花，春季重要观赏植物', 1, '1', NOW()),

-- 栎属植物
(3, 'Quercus acutissima', '麻栎', '橡树、青冈', 
'落叶乔木，高达30米。树皮深灰褐色，深纵裂。叶长椭圆状披针形，长8-19厘米，边缘有刺芒状锯齿。坚果卵形或椭圆形。', 
'喜光，耐干旱瘠薄，适应性强', 
'分布于中国华北、华中、华南各地，朝鲜、日本也有分布', 
'木材坚硬，可供建筑、家具用材；树皮、壳斗富含单宁，可提取栲胶；坚果可食用或作饲料', 
'无危', '无危', 1, 'admin', '重要的用材树种', 1, '1', NOW()),

(3, 'Quercus variabilis', '栓皮栎', '软木栎', 
'落叶乔木，高达30米。树皮灰褐色，木栓层发达，可剥离。叶长椭圆状披针形，长8-15厘米，边缘有刺芒状锯齿。坚果卵形。', 
'喜光，耐干旱瘠薄，深根性', 
'分布于中国华北、华中、西南各地', 
'树皮木栓层可作软木原料；木材坚硬，供建筑、家具用材；坚果可食用或作饲料；树皮可提取栲胶', 
'无危', '无危', 1, 'admin', '重要的软木资源树种', 1, '1', NOW()),

-- 栗属植物
(4, 'Castanea mollissima', '板栗', '栗子、毛栗', 
'落叶乔木，高达20米。树皮暗灰色，不规则深裂。叶长椭圆形至长椭圆状披针形，长10-22厘米，边缘有锯齿。坚果2-3个包于壳斗内，成熟时壳斗4瓣裂。', 
'喜光，喜温暖湿润气候，耐寒，不耐水湿', 
'原产中国，分布于华北、华中、西南各地，现各地广泛栽培', 
'坚果营养丰富，可生食、炒食或加工；木材坚硬，供建筑、家具用材；树皮、壳斗可提取栲胶', 
'无危', '无危', 1, 'admin', '中国重要的干果树种', 1, '1', NOW()),

(4, 'Castanea henryi', '锥栗', '珍珠栗、棋子栗', 
'落叶乔木，高达25米。树皮灰褐色，纵裂。叶长椭圆形或长椭圆状披针形，长8-17厘米。坚果单生于壳斗内，圆锥形。', 
'喜温暖湿润气候，耐阴，喜深厚肥沃土壤', 
'分布于中国长江流域及以南各地', 
'坚果小而味甜，品质优良，可生食或炒食；木材供建筑、家具用材', 
'无危', '无危', 1, 'admin', '优良的干果树种', 1, '1', NOW());

-- ==========================================
-- 3. 更新统计信息
-- ==========================================

-- 提交事务
COMMIT;

SET FOREIGN_KEY_CHECKS = 1;

-- 查询验证
SELECT 
    p.plant_id,
    p.chinese_name,
    p.species_name_latin,
    g.genus_name_chinese,
    f.family_name_chinese,
    p.protection_level
FROM bio_plants p
LEFT JOIN bio_genus g ON p.genus_id = g.genus_id
LEFT JOIN bio_family f ON g.family_id = f.family_id
ORDER BY p.plant_id;
