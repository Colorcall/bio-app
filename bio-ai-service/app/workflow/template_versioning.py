"""
Phase 6: Workflow Template Versioning

Provides version control for workflow templates with:
- Version history tracking
- Template migration support
- Snapshot and restore capabilities
- Template library management
"""

import json
import uuid
from typing import Optional, List, Dict, Any
from datetime import datetime
from dataclasses import dataclass, field
from enum import Enum

from app.core.logging import get_logger
from app.core.config import get_settings

logger = get_logger(__name__)
settings = get_settings()

_template_table_ready: bool = False


def _parse_db_url(url: str) -> dict:
    """Parse MySQL URL to connection params"""
    from urllib.parse import urlparse
    parsed = urlparse(url.replace("mysql+pymysql://", "mysql://"))
    return {
        "host": parsed.hostname or "localhost",
        "port": parsed.port or 3306,
        "user": parsed.username or "root",
        "password": parsed.password or "",
        "database": parsed.path.lstrip("/").split("?")[0],
    }


class TemplateStatus(str, Enum):
    """Template status"""
    DRAFT = "draft"
    PUBLISHED = "published"
    DEPRECATED = "deprecated"
    ARCHIVED = "archived"


@dataclass
class TemplateVersion:
    """A versioned workflow template"""
    id: str = field(default_factory=lambda: str(uuid.uuid4()))
    template_id: str = ""
    version: int = 1
    version_tag: str = "1.0.0"
    
    # Template content
    name: str = ""
    description: str = ""
    nodes_json: str = "[]"
    edges_json: str = "[]"
    input_schema_json: str = "{}"
    
    # Metadata
    tenant_id: int = 0
    created_by: int = 0
    status: TemplateStatus = TemplateStatus.DRAFT
    changelog: str = ""
    
    # Timestamps
    created_at: datetime = field(default_factory=datetime.now)
    published_at: Optional[datetime] = None


def db_ensure_template_tables():
    """Ensure template versioning tables exist"""
    global _template_table_ready
    if _template_table_ready:
        return
    
    try:
        import pymysql
        db_params = _parse_db_url(settings.bio_ai_db_url)
        conn = pymysql.connect(
            host=db_params["host"],
            port=db_params["port"],
            user=db_params["user"],
            password=db_params["password"],
            database=db_params["database"],
            charset="utf8mb4",
        )
        cursor = conn.cursor()
        
        # Create template table
        cursor.execute("""
            CREATE TABLE IF NOT EXISTS bio_ai_workflow_template (
                id VARCHAR(64) PRIMARY KEY,
                tenant_id BIGINT NOT NULL,
                name VARCHAR(255) NOT NULL,
                description TEXT,
                category VARCHAR(64) DEFAULT 'general',
                is_builtin BOOLEAN DEFAULT FALSE,
                current_version INT DEFAULT 1,
                usage_count INT DEFAULT 0,
                created_by BIGINT,
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                INDEX idx_tenant_id (tenant_id),
                INDEX idx_category (category)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """)
        
        # Create template version table
        cursor.execute("""
            CREATE TABLE IF NOT EXISTS bio_ai_workflow_template_version (
                id VARCHAR(64) PRIMARY KEY,
                template_id VARCHAR(64) NOT NULL,
                tenant_id BIGINT NOT NULL,
                version INT NOT NULL,
                version_tag VARCHAR(32) DEFAULT '1.0.0',
                name VARCHAR(255) NOT NULL,
                description TEXT,
                nodes_json JSON,
                edges_json JSON,
                input_schema_json JSON,
                status VARCHAR(32) DEFAULT 'draft',
                changelog TEXT,
                created_by BIGINT,
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                published_at DATETIME,
                INDEX idx_template_id (template_id),
                INDEX idx_tenant_id (tenant_id),
                UNIQUE KEY uk_template_version (template_id, version)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """)
        
        conn.commit()
        cursor.close()
        conn.close()
        
        _template_table_ready = True
        logger.info("Template versioning tables created/verified")
        
    except Exception as e:
        logger.warning(f"Failed to create template tables: {e}")


def db_save_template(
    template_id: str,
    tenant_id: int,
    name: str,
    description: str = "",
    category: str = "general",
    is_builtin: bool = False,
    created_by: int = 0,
):
    """Save or update template metadata"""
    db_ensure_template_tables()
    
    try:
        import pymysql
        db_params = _parse_db_url(settings.bio_ai_db_url)
        conn = pymysql.connect(
            host=db_params["host"],
            port=db_params["port"],
            user=db_params["user"],
            password=db_params["password"],
            database=db_params["database"],
            charset="utf8mb4",
        )
        cursor = conn.cursor()
        
        cursor.execute("""
            INSERT INTO bio_ai_workflow_template 
            (id, tenant_id, name, description, category, is_builtin, created_by)
            VALUES (%s, %s, %s, %s, %s, %s, %s)
            ON DUPLICATE KEY UPDATE
            name = VALUES(name),
            description = VALUES(description),
            category = VALUES(category),
            updated_at = CURRENT_TIMESTAMP
        """, (template_id, tenant_id, name, description, category, is_builtin, created_by))
        
        conn.commit()
        cursor.close()
        conn.close()
        
    except Exception as e:
        logger.warning(f"Failed to save template: {e}")


def db_save_template_version(
    version_id: str,
    template_id: str,
    tenant_id: int,
    version: int,
    version_tag: str,
    name: str,
    description: str,
    nodes: List[Dict],
    edges: List[Dict],
    input_schema: Dict,
    status: str = "draft",
    changelog: str = "",
    created_by: int = 0,
):
    """Save template version"""
    db_ensure_template_tables()
    
    try:
        import pymysql
        db_params = _parse_db_url(settings.bio_ai_db_url)
        conn = pymysql.connect(
            host=db_params["host"],
            port=db_params["port"],
            user=db_params["user"],
            password=db_params["password"],
            database=db_params["database"],
            charset="utf8mb4",
        )
        cursor = conn.cursor()
        
        cursor.execute("""
            INSERT INTO bio_ai_workflow_template_version 
            (id, template_id, tenant_id, version, version_tag, name, description,
             nodes_json, edges_json, input_schema_json, status, changelog, created_by)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
        """, (
            version_id, template_id, tenant_id, version, version_tag,
            name, description,
            json.dumps(nodes, ensure_ascii=False),
            json.dumps(edges, ensure_ascii=False),
            json.dumps(input_schema, ensure_ascii=False),
            status, changelog, created_by,
        ))
        
        # Update template current version
        cursor.execute("""
            UPDATE bio_ai_workflow_template 
            SET current_version = %s, updated_at = CURRENT_TIMESTAMP
            WHERE id = %s
        """, (version, template_id))
        
        conn.commit()
        cursor.close()
        conn.close()
        
    except Exception as e:
        logger.warning(f"Failed to save template version: {e}")


def db_publish_template_version(
    version_id: str,
    tenant_id: int,
):
    """Publish a template version"""
    db_ensure_template_tables()
    
    try:
        import pymysql
        db_params = _parse_db_url(settings.bio_ai_db_url)
        conn = pymysql.connect(
            host=db_params["host"],
            port=db_params["port"],
            user=db_params["user"],
            password=db_params["password"],
            database=db_params["database"],
            charset="utf8mb4",
        )
        cursor = conn.cursor()
        
        cursor.execute("""
            UPDATE bio_ai_workflow_template_version 
            SET status = 'published', published_at = CURRENT_TIMESTAMP
            WHERE id = %s AND tenant_id = %s
        """, (version_id, tenant_id))
        
        conn.commit()
        cursor.close()
        conn.close()
        
    except Exception as e:
        logger.warning(f"Failed to publish template version: {e}")


def db_list_templates(
    tenant_id: int,
    category: Optional[str] = None,
    include_builtin: bool = True,
) -> List[Dict[str, Any]]:
    """List available templates"""
    db_ensure_template_tables()
    
    try:
        import pymysql
        db_params = _parse_db_url(settings.bio_ai_db_url)
        conn = pymysql.connect(
            host=db_params["host"],
            port=db_params["port"],
            user=db_params["user"],
            password=db_params["password"],
            database=db_params["database"],
            charset="utf8mb4",
            cursorclass=pymysql.cursors.DictCursor,
        )
        cursor = conn.cursor()
        
        sql = "SELECT * FROM bio_ai_workflow_template WHERE (tenant_id = %s"
        params: List[Any] = [tenant_id]
        
        if include_builtin:
            sql += " OR is_builtin = TRUE)"
        else:
            sql += ")"
        
        if category:
            sql += " AND category = %s"
            params.append(category)
        
        sql += " ORDER BY updated_at DESC"
        
        cursor.execute(sql, tuple(params))
        results = cursor.fetchall()
        
        cursor.close()
        conn.close()
        
        return results
        
    except Exception as e:
        logger.warning(f"Failed to list templates: {e}")
        return []


def db_get_template_version(
    template_id: str,
    tenant_id: int,
    version: Optional[int] = None,
) -> Optional[Dict[str, Any]]:
    """Get specific template version (latest if version not specified)"""
    db_ensure_template_tables()
    
    try:
        import pymysql
        db_params = _parse_db_url(settings.bio_ai_db_url)
        conn = pymysql.connect(
            host=db_params["host"],
            port=db_params["port"],
            user=db_params["user"],
            password=db_params["password"],
            database=db_params["database"],
            charset="utf8mb4",
            cursorclass=pymysql.cursors.DictCursor,
        )
        cursor = conn.cursor()
        
        if version:
            cursor.execute("""
                SELECT * FROM bio_ai_workflow_template_version 
                WHERE template_id = %s AND tenant_id = %s AND version = %s
            """, (template_id, tenant_id, version))
        else:
            cursor.execute("""
                SELECT * FROM bio_ai_workflow_template_version 
                WHERE template_id = %s AND tenant_id = %s
                ORDER BY version DESC LIMIT 1
            """, (template_id, tenant_id))
        
        result = cursor.fetchone()
        
        cursor.close()
        conn.close()
        
        if result:
            # Parse JSON fields
            for field in ["nodes_json", "edges_json", "input_schema_json"]:
                if result.get(field):
                    try:
                        result[field.replace("_json", "")] = json.loads(result[field])
                    except Exception:
                        pass
        
        return result
        
    except Exception as e:
        logger.warning(f"Failed to get template version: {e}")
        return None


def db_list_template_versions(
    template_id: str,
    tenant_id: int,
) -> List[Dict[str, Any]]:
    """List all versions of a template"""
    db_ensure_template_tables()
    
    try:
        import pymysql
        db_params = _parse_db_url(settings.bio_ai_db_url)
        conn = pymysql.connect(
            host=db_params["host"],
            port=db_params["port"],
            user=db_params["user"],
            password=db_params["password"],
            database=db_params["database"],
            charset="utf8mb4",
            cursorclass=pymysql.cursors.DictCursor,
        )
        cursor = conn.cursor()
        
        cursor.execute("""
            SELECT id, template_id, version, version_tag, name, status, 
                   changelog, created_by, created_at, published_at
            FROM bio_ai_workflow_template_version 
            WHERE template_id = %s AND tenant_id = %s
            ORDER BY version DESC
        """, (template_id, tenant_id))
        
        results = cursor.fetchall()
        
        cursor.close()
        conn.close()
        
        return results
        
    except Exception as e:
        logger.warning(f"Failed to list template versions: {e}")
        return []


def db_increment_template_usage(template_id: str):
    """Increment template usage count"""
    db_ensure_template_tables()
    
    try:
        import pymysql
        db_params = _parse_db_url(settings.bio_ai_db_url)
        conn = pymysql.connect(
            host=db_params["host"],
            port=db_params["port"],
            user=db_params["user"],
            password=db_params["password"],
            database=db_params["database"],
            charset="utf8mb4",
        )
        cursor = conn.cursor()
        
        cursor.execute("""
            UPDATE bio_ai_workflow_template 
            SET usage_count = usage_count + 1
            WHERE id = %s
        """, (template_id,))
        
        conn.commit()
        cursor.close()
        conn.close()
        
    except Exception as e:
        logger.warning(f"Failed to increment template usage: {e}")


class TemplateManager:
    """
    Template version manager
    
    Provides high-level operations for template versioning
    """
    
    def create_template(
        self,
        tenant_id: int,
        name: str,
        description: str,
        nodes: List[Dict],
        edges: List[Dict],
        input_schema: Dict,
        category: str = "general",
        created_by: int = 0,
        is_builtin: bool = False,
    ) -> str:
        """Create new template with initial version"""
        template_id = str(uuid.uuid4())
        version_id = str(uuid.uuid4())
        
        # Save template metadata
        db_save_template(
            template_id=template_id,
            tenant_id=tenant_id,
            name=name,
            description=description,
            category=category,
            is_builtin=is_builtin,
            created_by=created_by,
        )
        
        # Save initial version
        db_save_template_version(
            version_id=version_id,
            template_id=template_id,
            tenant_id=tenant_id,
            version=1,
            version_tag="1.0.0",
            name=name,
            description=description,
            nodes=nodes,
            edges=edges,
            input_schema=input_schema,
            status="draft",
            changelog="Initial version",
            created_by=created_by,
        )
        
        logger.info(f"Created template {template_id} with version 1")
        return template_id
    
    def create_version(
        self,
        template_id: str,
        tenant_id: int,
        name: str,
        description: str,
        nodes: List[Dict],
        edges: List[Dict],
        input_schema: Dict,
        version_tag: str,
        changelog: str,
        created_by: int = 0,
    ) -> str:
        """Create new version of existing template"""
        # Get current version
        versions = db_list_template_versions(template_id, tenant_id)
        new_version = (versions[0]["version"] if versions else 0) + 1
        
        version_id = str(uuid.uuid4())
        
        db_save_template_version(
            version_id=version_id,
            template_id=template_id,
            tenant_id=tenant_id,
            version=new_version,
            version_tag=version_tag,
            name=name,
            description=description,
            nodes=nodes,
            edges=edges,
            input_schema=input_schema,
            status="draft",
            changelog=changelog,
            created_by=created_by,
        )
        
        logger.info(f"Created template {template_id} version {new_version}")
        return version_id
    
    def publish_version(self, version_id: str, tenant_id: int):
        """Publish a template version"""
        db_publish_template_version(version_id, tenant_id)
        logger.info(f"Published template version {version_id}")
    
    def get_latest_version(
        self,
        template_id: str,
        tenant_id: int,
    ) -> Optional[Dict]:
        """Get latest version of a template"""
        return db_get_template_version(template_id, tenant_id)
    
    def list_templates(
        self,
        tenant_id: int,
        category: Optional[str] = None,
    ) -> List[Dict]:
        """List available templates"""
        return db_list_templates(tenant_id, category)
    
    def record_usage(self, template_id: str):
        """Record template usage"""
        db_increment_template_usage(template_id)


# Singleton instance
_template_manager: Optional[TemplateManager] = None


def get_template_manager() -> TemplateManager:
    """Get template manager singleton"""
    global _template_manager
    if _template_manager is None:
        _template_manager = TemplateManager()
    return _template_manager
