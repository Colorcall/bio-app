"""
Semantic Data Layer for Text2SQL (Phase E)

Provides per-datasource schema definitions with:
- Column descriptions, business terms, and sample values
- Table relationships
- Data hints for SQL generation

Inspired by PandaAI's semantic layer concept.
Storage: MySQL (bio_ai_semantic_layer table) with YAML content.
"""

import json
import yaml
from typing import Any, Dict, List, Optional
from dataclasses import dataclass, field
from datetime import datetime

from app.core.logging import get_logger
from app.datasource.models import TableSchema

logger = get_logger(__name__)


@dataclass
class ColumnSemantic:
    """Semantic definition for a single column."""
    name: str
    description: str = ""
    business_term: str = ""  # e.g. "保护级别" for "protection_level"
    examples: List[str] = field(default_factory=list)
    data_type_hint: str = ""  # e.g. "enum", "date", "numeric"
    enum_values: List[str] = field(default_factory=list)
    is_dimension: bool = False
    is_metric: bool = False


@dataclass
class RelationshipDef:
    """Table relationship definition."""
    target_table: str
    join_condition: str  # e.g. "genus_id = bio_classification.id"
    relation_type: str = "many-to-one"  # many-to-one, one-to-many, many-to-many
    description: str = ""


@dataclass
class TableSemantic:
    """Semantic definition for a single table."""
    name: str
    description: str = ""
    business_domain: str = ""  # e.g. "species", "monitoring", "classification"
    columns: Dict[str, ColumnSemantic] = field(default_factory=dict)
    relationships: List[RelationshipDef] = field(default_factory=list)
    data_hints: List[str] = field(default_factory=list)  # Free-text hints for SQL gen
    primary_key: str = "id"


@dataclass
class SemanticLayerDef:
    """Complete semantic layer definition for a datasource."""
    datasource_id: str
    datasource_name: str = ""
    version: str = "1.0"
    tables: Dict[str, TableSemantic] = field(default_factory=dict)
    global_hints: List[str] = field(default_factory=list)
    created_at: Optional[str] = None
    updated_at: Optional[str] = None

    def to_yaml(self) -> str:
        """Serialize to YAML string."""
        data = {
            "datasource": self.datasource_id,
            "datasource_name": self.datasource_name,
            "version": self.version,
            "global_hints": self.global_hints,
            "tables": {},
        }
        for tname, tdef in self.tables.items():
            table_data: Dict[str, Any] = {
                "description": tdef.description,
                "business_domain": tdef.business_domain,
                "primary_key": tdef.primary_key,
                "data_hints": tdef.data_hints,
                "columns": {},
                "relationships": [],
            }
            for cname, cdef in tdef.columns.items():
                col_data: Dict[str, Any] = {"description": cdef.description}
                if cdef.business_term:
                    col_data["business_term"] = cdef.business_term
                if cdef.examples:
                    col_data["examples"] = cdef.examples
                if cdef.enum_values:
                    col_data["enum_values"] = cdef.enum_values
                if cdef.data_type_hint:
                    col_data["type"] = cdef.data_type_hint
                if cdef.is_dimension:
                    col_data["is_dimension"] = True
                if cdef.is_metric:
                    col_data["is_metric"] = True
                table_data["columns"][cname] = col_data
            for rel in tdef.relationships:
                table_data["relationships"].append({
                    "table": rel.target_table,
                    "join": rel.join_condition,
                    "type": rel.relation_type,
                    "description": rel.description,
                })
            data["tables"][tname] = table_data
        return yaml.dump(data, allow_unicode=True, default_flow_style=False, sort_keys=False)

    @classmethod
    def from_yaml(cls, yaml_str: str) -> "SemanticLayerDef":
        """Deserialize from YAML string."""
        data = yaml.safe_load(yaml_str)
        if not data:
            raise ValueError("Empty YAML content")

        layer = cls(
            datasource_id=str(data.get("datasource", "")),
            datasource_name=data.get("datasource_name", ""),
            version=data.get("version", "1.0"),
            global_hints=data.get("global_hints", []),
        )

        for tname, tdata in data.get("tables", {}).items():
            table_sem = TableSemantic(
                name=tname,
                description=tdata.get("description", ""),
                business_domain=tdata.get("business_domain", ""),
                primary_key=tdata.get("primary_key", "id"),
                data_hints=tdata.get("data_hints", []),
            )
            for cname, cdata in tdata.get("columns", {}).items():
                table_sem.columns[cname] = ColumnSemantic(
                    name=cname,
                    description=cdata.get("description", ""),
                    business_term=cdata.get("business_term", ""),
                    examples=cdata.get("examples", []),
                    data_type_hint=cdata.get("type", ""),
                    enum_values=cdata.get("enum_values", []),
                    is_dimension=cdata.get("is_dimension", False),
                    is_metric=cdata.get("is_metric", False),
                )
            for rdata in tdata.get("relationships", []):
                table_sem.relationships.append(RelationshipDef(
                    target_table=rdata.get("table", ""),
                    join_condition=rdata.get("join", ""),
                    relation_type=rdata.get("type", "many-to-one"),
                    description=rdata.get("description", ""),
                ))
            layer.tables[tname] = table_sem

        return layer

    def to_prompt(self, table_names: Optional[List[str]] = None) -> str:
        """
        Convert semantic layer to a prompt section for LLM.
        
        Args:
            table_names: If provided, only include these tables.
            
        Returns:
            Formatted string for inclusion in SQL generation prompt.
        """
        lines = ["### 语义层补充信息\n"]

        if self.global_hints:
            lines.append("**全局提示:**")
            for hint in self.global_hints:
                lines.append(f"- {hint}")
            lines.append("")

        tables_to_include = self.tables
        if table_names:
            name_set = {n.lower() for n in table_names}
            tables_to_include = {k: v for k, v in self.tables.items() if k.lower() in name_set}

        for tname, tdef in tables_to_include.items():
            lines.append(f"**表 {tname}** — {tdef.description}")
            if tdef.business_domain:
                lines.append(f"  业务域: {tdef.business_domain}")

            # Column semantics
            cols_with_desc = [(c, d) for c, d in tdef.columns.items() if d.description]
            if cols_with_desc:
                lines.append("  字段语义:")
                for cname, cdef in cols_with_desc:
                    parts = [f"    - {cname}: {cdef.description}"]
                    if cdef.business_term:
                        parts.append(f"(业务术语: {cdef.business_term})")
                    if cdef.examples:
                        parts.append(f"示例: {', '.join(cdef.examples[:3])}")
                    if cdef.enum_values:
                        parts.append(f"可选值: {', '.join(cdef.enum_values)}")
                    lines.append(" ".join(parts))

            # Relationships
            if tdef.relationships:
                lines.append("  关联关系:")
                for rel in tdef.relationships:
                    lines.append(f"    - {tname} → {rel.target_table}: {rel.join_condition} ({rel.relation_type})")

            # Data hints
            if tdef.data_hints:
                lines.append("  数据提示:")
                for hint in tdef.data_hints:
                    lines.append(f"    - {hint}")

            lines.append("")

        return "\n".join(lines)


def auto_generate_semantic_layer(
    datasource_id: str,
    tables: List[TableSchema],
    datasource_name: str = "",
) -> SemanticLayerDef:
    """
    Auto-generate an initial semantic layer definition from database schema.
    
    This creates a starting point that can be refined by the user.
    """
    layer = SemanticLayerDef(
        datasource_id=datasource_id,
        datasource_name=datasource_name,
        version="1.0-auto",
    )

    for table in tables:
        table_sem = TableSemantic(
            name=table.name,
            description=table.comment or "",
        )

        # Classify business domain from table name
        name_lower = table.name.lower()
        if any(kw in name_lower for kw in ["bio_plant", "plant_monitor"]):
            table_sem.business_domain = "plants"
        elif any(kw in name_lower for kw in ["bio_animal", "animal"]):
            table_sem.business_domain = "animals"
        elif "classification" in name_lower:
            table_sem.business_domain = "classification"
        elif any(kw in name_lower for kw in ["sample", "survey", "monitor"]):
            table_sem.business_domain = "monitoring"
        elif any(kw in name_lower for kw in ["system_", "sys_", "infra_"]):
            table_sem.business_domain = "system"

        for col in table.columns:
            col_sem = ColumnSemantic(
                name=col.name,
                description=col.comment or "",
            )

            # Auto-classify dimension vs metric
            col_lower = col.name.lower()
            col_type = (col.type or "").lower()
            if any(kw in col_lower for kw in ["name", "type", "status", "category", "dept", "date", "time"]):
                col_sem.is_dimension = True
            elif any(kw in col_type for kw in ["int", "decimal", "float", "double", "numeric"]):
                if not col_lower.endswith("_id") and col_lower != "id":
                    col_sem.is_metric = True

            # Auto-detect enum type hints
            if any(kw in col_lower for kw in ["type", "status", "level", "grade"]):
                col_sem.data_type_hint = "enum"

            if col.is_primary_key:
                table_sem.primary_key = col.name

            table_sem.columns[col.name] = col_sem

        # Auto-detect relationships from column names
        for col in table.columns:
            if col.is_foreign_key and col.foreign_key_ref:
                ref_table = col.foreign_key_ref.split(".")[0]
                table_sem.relationships.append(RelationshipDef(
                    target_table=ref_table,
                    join_condition=f"{col.name} = {col.foreign_key_ref}",
                    relation_type="many-to-one",
                ))
            elif col.name.lower().endswith("_id") and col.name.lower() != "id":
                # Heuristic: xxx_id likely references xxx table
                prefix = col.name[:-3]
                table_sem.relationships.append(RelationshipDef(
                    target_table=prefix,
                    join_condition=f"{col.name} = {prefix}.id",
                    relation_type="many-to-one",
                    description=f"Auto-detected from column name {col.name}",
                ))

        layer.tables[table.name] = table_sem

    return layer


# ============================================================
# Persistence (MySQL bio_ai_semantic_layer table)
# ============================================================

_TABLE_DDL = """
CREATE TABLE IF NOT EXISTS bio_ai_semantic_layer (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    datasource_id VARCHAR(64) NOT NULL,
    content TEXT NOT NULL COMMENT 'YAML content',
    version VARCHAR(32) DEFAULT '1.0',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_ds (tenant_id, datasource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Semantic layer definitions';
"""


def db_ensure_semantic_layer_table() -> None:
    """Create semantic layer table if not exists."""
    from app.api.v1.db_service import _get_bio_ai_engine
    engine = _get_bio_ai_engine()
    if engine is None:
        logger.warning("Cannot ensure semantic_layer table: no DB engine")
        return
    from sqlalchemy import text
    with engine.connect() as conn:
        conn.execute(text(_TABLE_DDL))
        conn.commit()
    logger.info("Ensured bio_ai_semantic_layer table")


def db_get_semantic_layer(tenant_id: int, datasource_id: str) -> Optional[SemanticLayerDef]:
    """Load semantic layer from DB."""
    from app.api.v1.db_service import _get_bio_ai_engine
    engine = _get_bio_ai_engine()
    if engine is None:
        return None
    from sqlalchemy import text
    with engine.connect() as conn:
        row = conn.execute(
            text("SELECT content FROM bio_ai_semantic_layer WHERE tenant_id = :tid AND datasource_id = :did"),
            {"tid": tenant_id, "did": str(datasource_id)},
        ).fetchone()
    if not row:
        return None
    try:
        return SemanticLayerDef.from_yaml(row[0])
    except Exception as e:
        logger.error(f"Failed to parse semantic layer YAML: {e}")
        return None


def db_save_semantic_layer(tenant_id: int, layer: SemanticLayerDef) -> bool:
    """Save or update semantic layer in DB."""
    from app.api.v1.db_service import _get_bio_ai_engine
    engine = _get_bio_ai_engine()
    if engine is None:
        return False
    yaml_content = layer.to_yaml()
    from sqlalchemy import text
    with engine.connect() as conn:
        # Upsert
        conn.execute(text("""
            INSERT INTO bio_ai_semantic_layer (tenant_id, datasource_id, content, version)
            VALUES (:tid, :did, :content, :ver)
            ON DUPLICATE KEY UPDATE content = :content, version = :ver, updated_at = NOW()
        """), {
            "tid": tenant_id,
            "did": layer.datasource_id,
            "content": yaml_content,
            "ver": layer.version,
        })
        conn.commit()
    return True


def db_delete_semantic_layer(tenant_id: int, datasource_id: str) -> bool:
    """Delete semantic layer from DB."""
    from app.api.v1.db_service import _get_bio_ai_engine
    engine = _get_bio_ai_engine()
    if engine is None:
        return False
    from sqlalchemy import text
    with engine.connect() as conn:
        result = conn.execute(
            text("DELETE FROM bio_ai_semantic_layer WHERE tenant_id = :tid AND datasource_id = :did"),
            {"tid": tenant_id, "did": str(datasource_id)},
        )
        conn.commit()
    return result.rowcount > 0
