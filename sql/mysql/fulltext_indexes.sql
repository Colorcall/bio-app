-- ============================================
-- FULLTEXT Indexes for Unified Search
-- Biodiversity System - Phase 3.1
-- Date: 2026-01-31
-- ============================================

-- Check if FULLTEXT indexes exist before creating
-- SELECT INDEX_NAME FROM information_schema.STATISTICS 
-- WHERE TABLE_SCHEMA = DATABASE() AND INDEX_NAME LIKE 'ft_%';

-- ============================================
-- Bio Animals FULLTEXT Index
-- ============================================
ALTER TABLE bio_animals ADD FULLTEXT INDEX ft_animals_search (chinese_name, alias, species_name_latin);

-- ============================================
-- Bio Plants FULLTEXT Index
-- ============================================
ALTER TABLE bio_plants ADD FULLTEXT INDEX ft_plants_search (chinese_name, alias, species_name_latin);

-- ============================================
-- Bio Fungi FULLTEXT Index
-- ============================================
ALTER TABLE bio_fungi ADD FULLTEXT INDEX ft_fungi_search (chinese_name, alias, species_name_latin);

-- ============================================
-- Verify FULLTEXT indexes
-- ============================================
-- SHOW INDEX FROM bio_animals WHERE Index_type = 'FULLTEXT';
-- SHOW INDEX FROM bio_plants WHERE Index_type = 'FULLTEXT';
-- SHOW INDEX FROM bio_fungi WHERE Index_type = 'FULLTEXT';
