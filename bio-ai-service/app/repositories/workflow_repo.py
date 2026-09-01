"""Repository for bio_ai_workflow_definition operations (Phase 1.7)."""

from typing import List, Optional, Dict, Any
from datetime import datetime

from app.models.db.workflow_definition import BioAiWorkflowDefinition
from app.repositories.base_repo import BaseRepository


class WorkflowRepository(BaseRepository):
    """CRUD operations for workflow definitions with tenant isolation."""

    def save(self, workflow_data: Dict[str, Any]) -> bool:
        """Save or update a workflow definition."""
        session = self.get_session()
        try:
            wf_id = workflow_data["id"]
            tenant_id = workflow_data["tenant_id"]
            existing = (
                session.query(BioAiWorkflowDefinition)
                .filter(
                    BioAiWorkflowDefinition.id == wf_id,
                    BioAiWorkflowDefinition.tenant_id == tenant_id,
                    BioAiWorkflowDefinition.deleted == 0,
                )
                .first()
            )
            if existing:
                existing.name = workflow_data.get("name", existing.name)
                existing.description = workflow_data.get("description", existing.description)
                existing.nodes_json = self._safe_json_dumps(workflow_data.get("nodes"))
                existing.edges_json = self._safe_json_dumps(workflow_data.get("edges"))
                existing.input_schema_json = self._safe_json_dumps(workflow_data.get("input_schema"))
                existing.output_schema_json = self._safe_json_dumps(workflow_data.get("output_schema"))
                existing.status = workflow_data.get("status", existing.status)
                existing.version = workflow_data.get("version", existing.version)
                existing.execution_count = workflow_data.get("execution_count", existing.execution_count)
                existing.success_count = workflow_data.get("success_count", existing.success_count)
                existing.update_time = datetime.now()
            else:
                obj = BioAiWorkflowDefinition(
                    id=wf_id,
                    tenant_id=tenant_id,
                    name=workflow_data["name"],
                    description=workflow_data.get("description"),
                    nodes_json=self._safe_json_dumps(workflow_data.get("nodes")),
                    edges_json=self._safe_json_dumps(workflow_data.get("edges")),
                    input_schema_json=self._safe_json_dumps(workflow_data.get("input_schema")),
                    output_schema_json=self._safe_json_dumps(workflow_data.get("output_schema")),
                    status=workflow_data.get("status", "draft"),
                    version=workflow_data.get("version", 1),
                    execution_count=workflow_data.get("execution_count", 0),
                    success_count=workflow_data.get("success_count", 0),
                    create_time=datetime.now(),
                    update_time=datetime.now(),
                )
                session.add(obj)
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get(self, wf_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiWorkflowDefinition)
                .filter(
                    BioAiWorkflowDefinition.id == wf_id,
                    BioAiWorkflowDefinition.tenant_id == tenant_id,
                    BioAiWorkflowDefinition.deleted == 0,
                )
                .first()
            )
            return self._to_dict(row) if row else None
        finally:
            session.close()

    def list_all(self, tenant_id: int) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiWorkflowDefinition)
                .filter(
                    BioAiWorkflowDefinition.tenant_id == tenant_id,
                    BioAiWorkflowDefinition.deleted == 0,
                )
                .order_by(BioAiWorkflowDefinition.create_time.desc())
                .all()
            )
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def delete(self, wf_id: str, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiWorkflowDefinition)
                .filter(
                    BioAiWorkflowDefinition.id == wf_id,
                    BioAiWorkflowDefinition.tenant_id == tenant_id,
                    BioAiWorkflowDefinition.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            row.deleted = 1
            row.update_time = datetime.now()
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def update_stats(self, wf_id: str, tenant_id: int, execution_count: int, success_count: int) -> bool:
        """Update execution statistics for a workflow."""
        session = self.get_session()
        try:
            row = (
                session.query(BioAiWorkflowDefinition)
                .filter(
                    BioAiWorkflowDefinition.id == wf_id,
                    BioAiWorkflowDefinition.tenant_id == tenant_id,
                    BioAiWorkflowDefinition.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            row.execution_count = execution_count
            row.success_count = success_count
            row.update_time = datetime.now()
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def _to_dict(self, row: BioAiWorkflowDefinition) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "name": row.name,
            "description": row.description,
            "nodes": self._safe_json_loads(row.nodes_json) or [],
            "edges": self._safe_json_loads(row.edges_json) or [],
            "input_schema": self._safe_json_loads(row.input_schema_json) or {},
            "output_schema": self._safe_json_loads(row.output_schema_json) or {},
            "status": row.status,
            "version": row.version,
            "execution_count": row.execution_count,
            "success_count": row.success_count,
            "created_at": row.create_time,
            "updated_at": row.update_time,
        }
