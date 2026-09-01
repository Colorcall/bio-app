-- 门户网站管理模块示例数据
-- 创建时间: 2025-12-11

-- 设置字符集
SET NAMES utf8mb4;

-- ==========================================
-- 1. 网站配置示例数据
-- ==========================================

-- 为租户1插入网站配置
INSERT IGNORE INTO `portal_website_config` (`tenant_id`, `website_name`, `website_logo`, `website_description`, `banner_title`, `banner_subtitle`, `reserve_intro`, `reserve_address`, `about_content`, `about_subtitle`, `mission`, `vision`, `core_values`, `establishment_year`, `footer_intro`, `contact_email`, `contact_phone`, `open_hours`, `copyright_text`, `creator`, `updater`) VALUES
(1, '荒野生物多样性保护区', 'https://example.com/logo.png', '保护自然，守护未来', '保护自然多样性，珍爱每一个物种', '探索我们保护荒野区域的丰富生物多样性。这里是数百种植物、动物和昆虫的家园。', '荒野生物多样性保护区成立于1985年，是一个致力于保护本地物种及其栖息地的自然保护区。', '荒野保护区，生态保护中心\n123 Nature Way, Wilderness County', '荒野国家级自然保护区致力于保护和维护我们地区独特的生物多样性。我们的保护区覆盖5,000多公顷的原始栖息地，为2,847多种物种提供庇护所。', '了解我们的保护使命与愿景', '紧跟"保护优先、科学管理、合理利用、持续发展"的原则，致力于打造国际一流的生态保护区。', '我们的愿景是创建一个人与自然和谐共存的世界，让生物多样性得到永续保护。', '保护、科学卓越、环境管理、公众教育和社区参与。', '1985', '荒野生物多样性保护区 - 保护自然，守护未来', 'info@wildernessreserve.org', '(555) 123-4567', '每日 6:00 AM - 6:00 PM\n全年开放（恶劣天气除外）', '© 2025 荒野生物多样性保护区 版权所有', '1', '1');

-- ==========================================
-- 2. 轮播图示例数据
-- ==========================================

-- 插入轮播图示例
INSERT INTO `portal_carousel` (`type`, `image_url`, `link_url`, `description`, `status`, `sort`, `tenant_id`, `creator`) VALUES
('banner', 'https://images.unsplash.com/photo-1441974231531-c6227db76b6e', '', '森林景观', 1, 100, 1, '1'),
('banner', 'https://images.unsplash.com/photo-1506905925346-21bda4d32df4', '', '湿地保护', 1, 90, 1, '1'),
('banner', 'https://images.unsplash.com/photo-1564760055775-d63b17a55c44', '', '野生动物', 1, 80, 1, '1');

-- 插入统计卡片示例
INSERT INTO `portal_carousel` (`type`, `image_url`, `value`, `description`, `icon`, `icon_color`, `status`, `sort`, `tenant_id`, `creator`) VALUES
('stat', 'https://images.unsplash.com/photo-1728932827680-6ff5c5e30f38', '2,847+', '已记录物种', 'Leaf', 'bg-[#3d4a35] text-white', 1, 100, 1, '1'),
('stat', 'https://images.unsplash.com/photo-1441974231531-c6227db76b6e', '5,000+', '公顷保护区', 'Trees', 'bg-[#7a8f6d] text-white', 1, 90, 1, '1'),
('stat', 'https://images.unsplash.com/photo-1564760055775-d63b17a55c44', '127', '受保护物种', 'Shield', 'bg-[#c4af7b] text-[#3d4a35]', 1, 80, 1, '1'),
('stat', 'https://images.unsplash.com/photo-1728932827680-6ff5c5e30f38', '15,000+', '欢迎自然爱好者', 'Users', 'bg-[#EEDC96] text-[#3d4a35]', 1, 70, 1, '1');

-- ==========================================
-- 3. 新闻示例数据
-- ==========================================

INSERT INTO `portal_news` (`title`, `summary`, `content`, `cover_image`, `author`, `publish_date`, `status`, `view_count`, `category`, `tags`, `sort`, `tenant_id`, `creator`) VALUES
('保护区发现珍稀物种荆三棱', '近日，我保护区工作人员在日常巡护中发现了国家二级保护植物荆三棱，这是该物种首次在本区域被记录。', 
 '<h2>重大发现</h2><p>2025年12月，保护区科研团队在进行植物资源调查时，在海拔800米的湿地区域发现了荆三棱的野生种群。</p><p>荆三棱是莎草科荆三棱属多年生草本植物，具有重要的药用价值和生态价值。</p><h3>保护意义</h3><p>此次发现不仅丰富了保护区的物种记录，也为该物种的保护研究提供了重要的本底资料。</p>', 
 'https://images.unsplash.com/photo-1441974231531-c6227db76b6e', '张三', NOW(), 1, 156, '保护动态', '["珍稀物种","荆三棱","新发现"]', 10, 1, '1'),

('科研团队完成2025年度生物多样性调查', '历时6个月的生物多样性本底调查工作圆满完成，共记录物种2000余种。',
 '<h2>调查成果</h2><p>本次调查覆盖保护区全境，采用样方法、样线法等多种调查方法，获得了大量第一手资料。</p><h3>主要成果</h3><ul><li>记录维管束植物1200种</li><li>记录脊椎动物300种</li><li>记录昆虫500种</li></ul><p>这些数据将为保护区的科学管理提供重要依据。</p>',
 'https://images.unsplash.com/photo-1506905925346-21bda4d32df4', '李四', NOW(), 1, 89, '科研进展', '["生物多样性","调查","科研"]', 8, 1, '1'),

('新版《生物多样性保护条例》正式实施', '2025年新修订的《生物多样性保护条例》于本月正式实施，为生物多样性保护工作提供了更强有力的法律保障。',
 '<h2>政策解读</h2><p>新条例在原有基础上，增加了多项创新性规定：</p><ol><li>建立生物多样性保护补偿机制</li><li>强化栖息地保护措施</li><li>完善公众参与机制</li></ol><p>保护区将严格按照新条例要求，进一步提升管理水平。</p>',
 'https://images.unsplash.com/photo-1564760055775-d63b17a55c44', '王五', NOW(), 1, 234, '政策法规', '["政策","法规","保护条例"]', 9, 1, '1');

-- 完成提示
SELECT '门户网站管理模块示例数据导入完成！' as message;
