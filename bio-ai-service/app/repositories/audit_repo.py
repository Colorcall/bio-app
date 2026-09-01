"""Repository for bio_ai_audit_log operations."""

from typing import List, Optional, Dict, Any
from datetime import datetime

from app.models.db.audit_log import BioAiAuditLog
from app.repositories.base_repo import BaseRepository


class AuditRepository(BaseRepository):
    """CRUD operations for audit logs with tenant isolation."""

    def save(
        self,
        audit_id: str,
        tenant_id: int,
        user_id: int,
        action: str,
        status: str,
        resource: str = None,
        request_summary: str = None,
        response_time_ms: int = 0,
        row_count: int = None,
        error_message: str = None,
        metadata: Dict[str, Any] = None,
    ) -> bool:
        session = self.get_session()
        try:
            obj = BioAiAuditLog(
                id=audit_id,
                tenant_id=tenant_id,
                user_id=user_id,
                action=action,
                status=status,
                resource=resource,
                request_summary=request_summary[:200] if request_summary else None,
                response_time_ms=int(response_time_ms or 0),
                row_count=row_count,
                error_message=error_message[:500] if error_message else None,
                metadata_json=self._safe_json_dumps(metadata),
                create_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def count(
        self,
        tenant_id: int,
        user_id: int = None,
        action: str = None,
        status: str = None,
        resource: str = None,
        from_time: Any = None,
        to_time: Any = None,
    ) -> int:
        session = self.get_session()
        try:
            q = session.query(BioAiAuditLog).filter(
                BioAiAuditLog.tenant_id == tenant_id,
                BioAiAuditLog.deleted == 0,
            )
            if user_id is not None:
                q = q.filter(BioAiAuditLog.user_id == user_id)
            if action:
                q = q.filter(BioAiAuditLog.action == action)
            if status:
                q = q.filter(BioAiAuditLog.status == status)
            if resource:
                q = q.filter(BioAiAuditLog.resource == resource)
            if from_time is not None:
                q = q.filter(BioAiAuditLog.create_time >= from_time)
            if to_time is not None:
                q = q.filter(BioAiAuditLog.create_time <= to_time)
            return q.count()
        finally:
            session.close()

    def list_logs(
        self,
        tenant_id: int,
        user_id: int = None,
        action: str = None,
        status: str = None,
        resource: str = None,
        from_time: Any = None,
        to_time: Any = None,
        limit: int = 50,
        offset: int = 0,
    ) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            q = session.query(BioAiAuditLog).filter(
                BioAiAuditLog.tenant_id == tenant_id,
                BioAiAuditLog.deleted == 0,
            )
            if user_id is not None:
                q = q.filter(BioAiAuditLog.user_id == user_id)
            if action:
                q = q.filter(BioAiAuditLog.action == action)
            if status:
                q = q.filter(BioAiAuditLog.status == status)
            if resource:
                q = q.filter(BioAiAuditLog.resource == resource)
            if from_time is not None:
                q = q.filter(BioAiAuditLog.create_time >= from_time)
            if to_time is not None:
                q = q.filter(BioAiAuditLog.create_time <= to_time)
            rows = q.order_by(BioAiAuditLog.create_time.desc()).offset(offset).limit(limit).all()
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def _to_dict(self, row: BioAiAuditLog) -> Dict[str, Any]:
        return {
            "id": str(row.id),
            "tenant_id": row.tenant_id,
            "user_id": row.user_id,
            "action": row.action,
            "status": row.status,
            "resource": row.resource,
            "request_summary": row.request_summary,
            "response_time_ms": row.response_time_ms,
            "row_count": row.row_count,
            "error_message": row.error_message,
            "metadata": self._safe_json_loads(row.metadata_json),
            "created_at": row.create_time,
        }
