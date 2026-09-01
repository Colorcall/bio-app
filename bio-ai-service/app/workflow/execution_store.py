"""
Phase 6: Workflow Execution Store with DB Persistence

Provides tenant-isolated storage for workflow executions with:
- MySQL persistence for execution records
- Node trace recording (input/output/duration/errors)
- Audit logging for HUMAN node approvals
- Query and filtering capabilities
"""

import json
from typing import Optional, List, Dict, Any
from datetime import datetime
from dataclasses import dataclass, field, asdict

from app.core.logging import get_logger
from app.core.config import get_settings
from app.core.audit import log_audit, AuditAction, AuditStatus

logger = get_logger(__name__)
settings = get_settings()

_execution_table_ready: bool = False


def _parse_db_url(url: str) -> dict:
    """Parse MySQL URL to connection params"""
    from urllib.parse import urlparse, parse_qs
    parsed = urlparse(url.replace("mysql+pymysql://", "mysql://"))
    return {
        "host": parsed.hostname or "localhost",
        "port": parsed.port or 3306,
        "user": parsed.username or "root",
        "password": parsed.password or "",
        "database": parsed.path.lstrip("/").split("?")[0],
    }


def db_ensure_workflow_execution_table():
    """Ensure workflow execution table exists (best-effort)"""
    global _execution_table_ready
    if _execution_table_ready:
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
            cursorclass=pymysql.cursors.DictCursor,
        )
        cursor = conn.cursor()
        
        # Create workflow execution table
        cursor.execute("""
            CREATE TABLE IF NOT EXISTS bio_ai_workflow_execution (
                id VARCHAR(64) PRIMARY KEY,
                tenant_id BIGINT NOT NULL,
                user_id BIGINT NOT NULL,
                workflow_id VARCHAR(64) NOT NULL,
                workflow_name VARCHAR(255) NOT NULL,
                workflow_version INT DEFAULT 1,
                status VARCHAR(32) NOT NULL,
                input_data JSON,
                output_data JSON,
                error TEXT,
                started_at DATETIME,
                completed_at DATETIME,
                duration_ms DOUBLE,
                node_count INT DEFAULT 0,
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                INDEX idx_tenant_id (tenant_id),
                INDEX idx_workflow_id (workflow_id),
                INDEX idx_status (status),
                INDEX idx_started_at (started_at)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """)
        
        # Create node execution table
        cursor.execute("""
            CREATE TABLE IF NOT EXISTS bio_ai_workflow_node_execution (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                execution_id VARCHAR(64) NOT NULL,
                tenant_id BIGINT NOT NULL,
                node_id VARCHAR(64) NOT NULL,
                node_name VARCHAR(255) NOT NULL,
                node_type VARCHAR(32) NOT NULL,
                status VARCHAR(32) NOT NULL,
                input_data JSON,
                output_data JSON,
                error TEXT,
                started_at DATETIME,
                completed_at DATETIME,
                duration_ms DOUBLE,
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                INDEX idx_execution_id (execution_id),
                INDEX idx_tenant_id (tenant_id),
                FOREIGN KEY (execution_id) REFERENCES bio_ai_workflow_execution(id) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """)
        
        # Create human approval audit table
        cursor.execute("""
            CREATE TABLE IF NOT EXISTS bio_ai_workflow_human_approval (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                execution_id VARCHAR(64) NOT NULL,
                tenant_id BIGINT NOT NULL,
                node_id VARCHAR(64) NOT NULL,
                node_name VARCHAR(255) NOT NULL,
                approver_id BIGINT NOT NULL,
                action VARCHAR(32) NOT NULL,
                comment TEXT,
                approval_data JSON,
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                INDEX idx_execution_id (execution_id),
                INDEX idx_tenant_id (tenant_id),
                INDEX idx_approver_id (approver_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """)
        
        conn.commit()
        cursor.close()
        conn.close()
        
        _execution_table_ready = True
        logger.info("Workflow execution tables created/verified")
        
    except Exception as e:
        logger.warning(f"Failed to create workflow execution tables: {e}")


def db_save_workflow_execution(
    execution_id: str,
    tenant_id: int,
    user_id: int,
    workflow_id: str,
    workflow_name: str,
    workflow_version: int,
    status: str,
    input_data: Optional[Dict] = None,
    output_data: Optional[Dict] = None,
    error: Optional[str] = None,
    started_at: Optional[datetime] = None,
    completed_at: Optional[datetime] = None,
    duration_ms: Optional[float] = None,
    node_count: int = 0,
):
    """Save or update workflow execution record"""
    db_ensure_workflow_execution_table()
    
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
            INSERT INTO bio_ai_workflow_execution 
            (id, tenant_id, user_id, workflow_id, workflow_name, workflow_version,
             status, input_data, output_data, error, started_at, completed_at, 
             duration_ms, node_count)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
            ON DUPLICATE KEY UPDATE
            status = VALUES(status),
            output_data = VALUES(output_data),
            error = VALUES(error),
            completed_at = VALUES(completed_at),
            duration_ms = VALUES(duration_ms),
            node_count = VALUES(node_count),
            updated_at = CURRENT_TIMESTAMP
        """, (
            execution_id, tenant_id, user_id, workflow_id, workflow_name,
            workflow_version, status,
            json.dumps(input_data, ensure_ascii=False, default=str) if input_data else None,
            json.dumps(output_data, ensure_ascii=False, default=str) if output_data else None,
            error[:2000] if error else None,
            started_at, completed_at, duration_ms, node_count,
        ))
        
        conn.commit()
        cursor.close()
        conn.close()
        
    except Exception as e:
        logger.warning(f"Failed to save workflow execution: {e}")


def db_save_node_execution(
    execution_id: str,
    tenant_id: int,
    node_id: str,
    node_name: str,
    node_type: str,
    status: str,
    input_data: Optional[Dict] = None,
    output_data: Optional[Dict] = None,
    error: Optional[str] = None,
    started_at: Optional[datetime] = None,
    completed_at: Optional[datetime] = None,
    duration_ms: Optional[float] = None,
):
    """Save node execution record"""
    db_ensure_workflow_execution_table()
    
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
            INSERT INTO bio_ai_workflow_node_execution 
            (execution_id, tenant_id, node_id, node_name, node_type, status,
             input_data, output_data, error, started_at, completed_at, duration_ms)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
        """, (
            execution_id, tenant_id, node_id, node_name, node_type, status,
            json.dumps(input_data, ensure_ascii=False, default=str) if input_data else None,
            json.dumps(output_data, ensure_ascii=False, default=str) if output_data else None,
            error[:2000] if error else None,
            started_at, completed_at, duration_ms,
        ))
        
        conn.commit()
        cursor.close()
        conn.close()
        
    except Exception as e:
        logger.warning(f"Failed to save node execution: {e}")


def db_save_human_approval(
    execution_id: str,
    tenant_id: int,
    node_id: str,
    node_name: str,
    approver_id: int,
    action: str,
    comment: Optional[str] = None,
    approval_data: Optional[Dict] = None,
):
    """Save human approval audit record"""
    db_ensure_workflow_execution_table()
    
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
            INSERT INTO bio_ai_workflow_human_approval 
            (execution_id, tenant_id, node_id, node_name, approver_id, action, comment, approval_data)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s)
        """, (
            execution_id, tenant_id, node_id, node_name, approver_id, action,
            comment[:1000] if comment else None,
            json.dumps(approval_data, ensure_ascii=False, default=str) if approval_data else None,
        ))
        
        conn.commit()
        cursor.close()
        conn.close()
        
        # Also log to audit system
        log_audit(
            action=AuditAction.PERMISSION_CHECK,
            tenant_id=tenant_id,
            user_id=approver_id,
            status=AuditStatus.SUCCESS if action == "approve" else AuditStatus.DENIED,
            resource=f"workflow_execution:{execution_id}",
            request_summary=f"Human approval for node {node_name}: {action}",
            workflow_node=node_id,
            approval_action=action,
            approval_comment=comment,
        )
        
    except Exception as e:
        logger.warning(f"Failed to save human approval: {e}")


def db_list_workflow_executions(
    tenant_id: int,
    workflow_id: Optional[str] = None,
    status: Optional[str] = None,
    limit: int = 50,
    offset: int = 0,
) -> List[Dict[str, Any]]:
    """List workflow executions with filters"""
    db_ensure_workflow_execution_table()
    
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
        
        sql = "SELECT * FROM bio_ai_workflow_execution WHERE tenant_id = %s"
        params: List[Any] = [tenant_id]
        
        if workflow_id:
            sql += " AND workflow_id = %s"
            params.append(workflow_id)
        if status:
            sql += " AND status = %s"
            params.append(status)
        
        sql += " ORDER BY started_at DESC LIMIT %s OFFSET %s"
        params.extend([limit, offset])
        
        cursor.execute(sql, tuple(params))
        results = cursor.fetchall()
        
        cursor.close()
        conn.close()
        
        # Parse JSON fields
        for row in results:
            if row.get("input_data"):
                try:
                    row["input_data"] = json.loads(row["input_data"])
                except Exception:
                    pass
            if row.get("output_data"):
                try:
                    row["output_data"] = json.loads(row["output_data"])
                except Exception:
                    pass
        
        return results
        
    except Exception as e:
        logger.warning(f"Failed to list workflow executions: {e}")
        return []


def db_get_execution_with_nodes(
    execution_id: str,
    tenant_id: int,
) -> Optional[Dict[str, Any]]:
    """Get execution with all node executions"""
    db_ensure_workflow_execution_table()
    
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
        
        # Get execution
        cursor.execute("""
            SELECT * FROM bio_ai_workflow_execution 
            WHERE id = %s AND tenant_id = %s
        """, (execution_id, tenant_id))
        execution = cursor.fetchone()
        
        if not execution:
            cursor.close()
            conn.close()
            return None
        
        # Parse JSON
        if execution.get("input_data"):
            try:
                execution["input_data"] = json.loads(execution["input_data"])
            except Exception:
                pass
        if execution.get("output_data"):
            try:
                execution["output_data"] = json.loads(execution["output_data"])
            except Exception:
                pass
        
        # Get node executions
        cursor.execute("""
            SELECT * FROM bio_ai_workflow_node_execution 
            WHERE execution_id = %s AND tenant_id = %s
            ORDER BY started_at ASC
        """, (execution_id, tenant_id))
        nodes = cursor.fetchall()
        
        for node in nodes:
            if node.get("input_data"):
                try:
                    node["input_data"] = json.loads(node["input_data"])
                except Exception:
                    pass
            if node.get("output_data"):
                try:
                    node["output_data"] = json.loads(node["output_data"])
                except Exception:
                    pass
        
        execution["node_executions"] = nodes
        
        # Get human approvals
        cursor.execute("""
            SELECT * FROM bio_ai_workflow_human_approval 
            WHERE execution_id = %s AND tenant_id = %s
            ORDER BY created_at ASC
        """, (execution_id, tenant_id))
        approvals = cursor.fetchall()
        
        for approval in approvals:
            if approval.get("approval_data"):
                try:
                    approval["approval_data"] = json.loads(approval["approval_data"])
                except Exception:
                    pass
        
        execution["human_approvals"] = approvals
        
        cursor.close()
        conn.close()
        
        return execution
        
    except Exception as e:
        logger.warning(f"Failed to get execution with nodes: {e}")
        return None


def db_count_workflow_executions(
    tenant_id: int,
    workflow_id: Optional[str] = None,
    status: Optional[str] = None,
) -> int:
    """Count workflow executions"""
    db_ensure_workflow_execution_table()
    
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
        
        sql = "SELECT COUNT(*) FROM bio_ai_workflow_execution WHERE tenant_id = %s"
        params: List[Any] = [tenant_id]
        
        if workflow_id:
            sql += " AND workflow_id = %s"
            params.append(workflow_id)
        if status:
            sql += " AND status = %s"
            params.append(status)
        
        cursor.execute(sql, tuple(params))
        count = cursor.fetchone()[0]
        
        cursor.close()
        conn.close()
        
        return count
        
    except Exception as e:
        logger.warning(f"Failed to count workflow executions: {e}")
        return 0
