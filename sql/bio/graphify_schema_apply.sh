#!/usr/bin/env bash
# Apply graphify schema idempotently (MySQL doesn't support ADD COLUMN IF NOT EXISTS reliably)
set -e
MYSQL="mysql -h 127.0.0.1 -uroot -p123456 -D ruoyi-vue-pro -N -s"

col_exists() {  # table col
  [ "$($MYSQL -e "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='ruoyi-vue-pro' AND table_name='$1' AND column_name='$2'" 2>/dev/null)" = "1" ]
}

idx_exists() {  # table idx
  [ "$($MYSQL -e "SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='ruoyi-vue-pro' AND table_name='$1' AND index_name='$2'" 2>/dev/null | head -1)" != "0" ]
}

add_col() { # table col definition
  if col_exists "$1" "$2"; then echo "  skip $1.$2"; else
    echo "  add  $1.$2"; $MYSQL -e "ALTER TABLE $1 ADD COLUMN $2 $3"
  fi
}

# 1. Create concept table (CREATE TABLE IF NOT EXISTS is supported)
$MYSQL < /dev/stdin <<'SQL'
CREATE TABLE IF NOT EXISTS bio_ai_wiki_concept (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id       BIGINT NOT NULL,
    name            VARCHAR(256) NOT NULL,
    normalized_name VARCHAR(256) NOT NULL,
    concept_type    VARCHAR(64)  NOT NULL DEFAULT 'concept',
    aliases_json    TEXT         NULL,
    description     TEXT         NULL,
    community_id    INT          NULL,
    degree          INT          NULL DEFAULT 0,
    pagerank        FLOAT        NULL,
    confidence      FLOAT        NULL,
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME     NULL     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         SMALLINT     NOT NULL DEFAULT 0,
    UNIQUE KEY uk_concept_tenant_norm (tenant_id, normalized_name),
    KEY idx_concept_tenant_type      (tenant_id, concept_type),
    KEY idx_concept_tenant_community (tenant_id, community_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS bio_ai_wiki_concept_link (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id    BIGINT  NOT NULL,
    page_id      BIGINT  NOT NULL,
    concept_id   BIGINT  NOT NULL,
    relation     VARCHAR(64) NOT NULL DEFAULT 'mentions',
    confidence   VARCHAR(16) NOT NULL DEFAULT 'EXTRACTED',
    weight       FLOAT   NULL DEFAULT 1.0,
    evidence     VARCHAR(512) NULL,
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NULL     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      SMALLINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_pclink_tenant_pair (tenant_id, page_id, concept_id, relation),
    KEY idx_pclink_tenant_page      (tenant_id, page_id),
    KEY idx_pclink_tenant_concept   (tenant_id, concept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
SQL
echo "[ok] concept tables"

# 2. Augment wiki_page
add_col bio_ai_wiki_page community_id "INT NULL"
add_col bio_ai_wiki_page pagerank     "FLOAT NULL"
add_col bio_ai_wiki_page degree       "INT NULL DEFAULT 0"

# 3. Augment wiki_link
add_col bio_ai_wiki_link source           "VARCHAR(64) NULL"
add_col bio_ai_wiki_link confidence_label "VARCHAR(16) NULL"
add_col bio_ai_wiki_link evidence         "VARCHAR(512) NULL"

echo "[ok] schema applied"
