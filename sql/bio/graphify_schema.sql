-- ============================================================================
-- Wiki Knowledge Graph Schema (graphify-inspired, Phase B)
-- ============================================================================
-- Adds:
--   * bio_ai_wiki_concept         — entity nodes extracted from pages
--   * bio_ai_wiki_concept_link    — page ↔ concept association
--   * community_id / pagerank / degree on bio_ai_wiki_page
--   * source / evidence on bio_ai_wiki_link for graphify-style audit trail
-- ============================================================================

-- 1. Concept node table
CREATE TABLE IF NOT EXISTS bio_ai_wiki_concept (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id       BIGINT NOT NULL,
    name            VARCHAR(256) NOT NULL           COMMENT 'Canonical display name',
    normalized_name VARCHAR(256) NOT NULL           COMMENT 'Lowercased / deduplicated key',
    concept_type    VARCHAR(64)  NOT NULL DEFAULT 'concept'
        COMMENT 'species|law|organization|location|concept|person|event',
    aliases_json    TEXT         NULL               COMMENT 'JSON array of aliases',
    description     TEXT         NULL               COMMENT 'Short LLM-written description',
    community_id    INT          NULL               COMMENT 'Leiden/Louvain cluster',
    degree          INT          NULL DEFAULT 0     COMMENT 'Number of pages referencing it',
    pagerank        FLOAT        NULL               COMMENT 'Normalized 0..1 PageRank',
    confidence      FLOAT        NULL               COMMENT 'Extraction confidence 0..1',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME     NULL     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         SMALLINT     NOT NULL DEFAULT 0,
    UNIQUE KEY uk_concept_tenant_norm (tenant_id, normalized_name),
    KEY idx_concept_tenant_type      (tenant_id, concept_type),
    KEY idx_concept_tenant_community (tenant_id, community_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Wiki knowledge graph concept nodes';

-- 2. Page ↔ Concept association
CREATE TABLE IF NOT EXISTS bio_ai_wiki_concept_link (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id    BIGINT  NOT NULL,
    page_id      BIGINT  NOT NULL,
    concept_id   BIGINT  NOT NULL,
    relation     VARCHAR(64) NOT NULL DEFAULT 'mentions'
        COMMENT 'mentions|defines|cites|subject_of',
    confidence   VARCHAR(16) NOT NULL DEFAULT 'EXTRACTED'
        COMMENT 'EXTRACTED|INFERRED|AMBIGUOUS',
    weight       FLOAT   NULL DEFAULT 1.0,
    evidence     VARCHAR(512) NULL   COMMENT 'Short evidence snippet from page',
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NULL     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      SMALLINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_pclink_tenant_pair (tenant_id, page_id, concept_id, relation),
    KEY idx_pclink_tenant_page      (tenant_id, page_id),
    KEY idx_pclink_tenant_concept   (tenant_id, concept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Wiki page-to-concept edges';

-- 3. Augment existing tables
-- community_id / pagerank / degree on page
ALTER TABLE bio_ai_wiki_page
    ADD COLUMN IF NOT EXISTS community_id INT NULL     COMMENT 'Leiden/Louvain cluster id' AFTER status,
    ADD COLUMN IF NOT EXISTS pagerank     FLOAT NULL   COMMENT 'Normalized 0..1 PageRank'   AFTER community_id,
    ADD COLUMN IF NOT EXISTS degree       INT NULL DEFAULT 0 COMMENT 'Total degree in page graph' AFTER pagerank;

-- source / evidence / confidence_label on wiki_link
ALTER TABLE bio_ai_wiki_link
    ADD COLUMN IF NOT EXISTS source            VARCHAR(64)  NULL
        COMMENT 'manual|llm|graph_builder|auto'   AFTER confidence,
    ADD COLUMN IF NOT EXISTS confidence_label  VARCHAR(16)  NULL
        COMMENT 'EXTRACTED|INFERRED|AMBIGUOUS'    AFTER source,
    ADD COLUMN IF NOT EXISTS evidence          VARCHAR(512) NULL
        COMMENT 'Snippet supporting the relation' AFTER confidence_label;

-- Index for community-based queries
CREATE INDEX IF NOT EXISTS idx_wiki_page_tenant_community
    ON bio_ai_wiki_page(tenant_id, community_id);
