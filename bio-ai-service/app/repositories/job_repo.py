"""Repository for bio_ai_job operations."""

import uuid
from typing import List, Optional, Dict, Any
from datetime import datetime

from app.models.db.job import BioAiJob
from app.repositories.base_repo import BaseRepository


class JobRepository(BaseRepository):
    """CRUD operations for async jobs with tenant isolation."""

    def create(
        self,
        tenant_id: int,
        job_type: str,
        payload: Dict[str, Any],
        created_by: int = None,
        idempotency_key: str = None,
    ) -> Dict[str, Any]:
        job_id = str(uuid.uuid4())
        session = self.get_session()
        try:
            obj = BioAiJob(
                id=job_id,
                tenant_id=tenant_id,
                type=job_type,
                status="pending",
                progress=0,
                payload=self._safe_json_dumps(payload) or "{}",
                created_by=created_by,
                idempotency_key=idempotency_key,
                create_time=datetime.now(),
                update_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            return self._to_dict(obj)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get(self, job_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiJob)
                .filter(BioAiJob.id == job_id, BioAiJob.tenant_id == tenant_id, BioAiJob.deleted == 0)
                .first()
            )
            return self._to_dict(row) if row else None
        finally:
            session.close()

    def get_any(self, job_id: str) -> Optional[Dict[str, Any]]:
        """Get job without tenant filter (for internal worker use)."""
        session = self.get_session()
        try:
            row = (
                session.query(BioAiJob)
                .filter(BioAiJob.id == job_id, BioAiJob.deleted == 0)
                .first()
            )
            return self._to_dict(row) if row else None
        finally:
            session.close()

    def get_by_idempotency_key(self, tenant_id: int, idempotency_key: str) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiJob)
                .filter(
                    BioAiJob.tenant_id == tenant_id,
                    BioAiJob.idempotency_key == idempotency_key,
                    BioAiJob.deleted == 0,
                )
                .order_by(BioAiJob.create_time.desc())
                .first()
            )
            return self._to_dict(row) if row else None
        finally:
            session.close()

    def list_jobs(
        self,
        tenant_id: int,
        job_type: str = None,
        status: str = None,
        limit: int = 50,
        offset: int = 0,
    ) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            q = session.query(BioAiJob).filter(
                BioAiJob.tenant_id == tenant_id, BioAiJob.deleted == 0
            )
            if job_type:
                q = q.filter(BioAiJob.type == job_type)
            if status:
                q = q.filter(BioAiJob.status == status)
            rows = q.order_by(BioAiJob.create_time.desc()).offset(offset).limit(limit).all()
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def count(self, tenant_id: int, job_type: str = None, status: str = None) -> int:
        session = self.get_session()
        try:
            q = session.query(BioAiJob).filter(
                BioAiJob.tenant_id == tenant_id, BioAiJob.deleted == 0
            )
            if job_type:
                q = q.filter(BioAiJob.type == job_type)
            if status:
                q = q.filter(BioAiJob.status == status)
            return q.count()
        finally:
            session.close()

    def update(self, job_id: str, tenant_id: int, updates: Dict[str, Any]) -> bool:
        if not updates:
            return False
        session = self.get_session()
        try:
            row = (
                session.query(BioAiJob)
                .filter(BioAiJob.id == job_id, BioAiJob.tenant_id == tenant_id, BioAiJob.deleted == 0)
                .first()
            )
            if not row:
                return False
            if "status" in updates and updates["status"] is not None:
                row.status = updates["status"]
            if "progress" in updates and updates["progress"] is not None:
                row.progress = int(updates["progress"])
            if "payload" in updates and updates["payload"] is not None:
                row.payload = self._safe_json_dumps(updates["payload"])
            if "result" in updates:
                row.result = self._safe_json_dumps(updates["result"])
            if "error" in updates:
                row.error = updates["error"]
            row.update_time = datetime.now()
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def cancel(self, job_id: str, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiJob)
                .filter(
                    BioAiJob.id == job_id,
                    BioAiJob.tenant_id == tenant_id,
                    BioAiJob.deleted == 0,
                    BioAiJob.status.in_(["pending", "running"]),
                )
                .first()
            )
            if not row:
                return False
            row.status = "canceled"
            row.update_time = datetime.now()
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def retry(self, job_id: str, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiJob)
                .filter(
                    BioAiJob.id == job_id,
                    BioAiJob.tenant_id == tenant_id,
                    BioAiJob.deleted == 0,
                    BioAiJob.status.in_(["failed", "canceled"]),
                )
                .first()
            )
            if not row:
                return False
            row.status = "pending"
            row.progress = 0
            row.result = None
            row.error = None
            row.update_time = datetime.now()
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def _to_dict(self, row: BioAiJob) -> Dict[str, Any]:
        return {
            "id": str(row.id),
            "tenant_id": row.tenant_id,
            "type": row.type,
            "status": row.status,
            "progress": row.progress,
            "payload": self._safe_json_loads(row.payload) or {},
            "result": self._safe_json_loads(row.result),
            "error": row.error,
            "created_at": row.create_time,
            "updated_at": row.update_time,
        }
