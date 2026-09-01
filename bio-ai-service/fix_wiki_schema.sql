-- Fix wiki page schema issues
-- 1. Increase source_id column size to handle URLs
-- 2. Ensure proper character set

ALTER TABLE bio_ai_wiki_page MODIFY COLUMN source_id VARCHAR(1024) NULL COMMENT '来源ID（URL或文档ID）';

-- Check if there are any existing records with long source_ids that were truncated
SELECT id, source_id, LENGTH(source_id) as source_length FROM bio_ai_wiki_page WHERE LENGTH(source_id) > 36;
