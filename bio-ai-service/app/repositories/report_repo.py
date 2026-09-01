"""Repository for bio_ai_report operations (Phase 1.8)."""

from typing import List, Optional, Dict, Any
from datetime import datetime

from app.models.db.report import BioAiReport
from app.repositories.base_repo import BaseRepository


class ReportRepository(BaseRepository):
    """CRUD operations for analysis reports with tenant isolation."""

    def create(
        self,
        report_id: str,
        tenant_id: int,
        user_id: int = None,
        title: str = "",
        analysis_type: str = None,
        status: str = "pending",
        output_format: str = None,
        request_data: Dict[str, Any] = None,
    ) -> Dict[str, Any]:
        session = self.get_session()
        try:
            obj = BioAiReport(
                id=report_id,
                tenant_id=tenant_id,
                user_id=user_id,
                title=title,
                analysis_type=analysis_type,
                status=status,
                output_format=output_format,
                request_json=self._safe_json_dumps(request_data),
                create_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            return self._to_dict(obj)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get(self, report_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiReport)
                .filter(
                    BioAiReport.id == report_id,
                    BioAiReport.tenant_id == tenant_id,
                    BioAiReport.deleted == 0,
                )
                .first()
            )
            return self._to_dict(row) if row else None
        finally:
            session.close()

    def list_reports(self, tenant_id: int, user_id: int = None, limit: int = 50) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            q = session.query(BioAiReport).filter(
                BioAiReport.tenant_id == tenant_id,
                BioAiReport.deleted == 0,
            )
            if user_id:
                q = q.filter(BioAiReport.user_id == user_id)
            rows = q.order_by(BioAiReport.create_time.desc()).limit(limit).all()
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def update(self, report_id: str, tenant_id: int, updates: Dict[str, Any]) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiReport)
                .filter(
                    BioAiReport.id == report_id,
                    BioAiReport.tenant_id == tenant_id,
                    BioAiReport.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            for field in ("status", "html_content", "file_path", "error_message"):
                if field in updates:
                    setattr(row, field, updates[field])
            if "result" in updates:
                row.result_json = self._safe_json_dumps(updates["result"])
            if "completed_at" in updates:
                row.completed_at = updates["completed_at"]
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def delete(self, report_id: str, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiReport)
                .filter(
                    BioAiReport.id == report_id,
                    BioAiReport.tenant_id == tenant_id,
                    BioAiReport.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            row.deleted = 1
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def _to_dict(self, row: BioAiReport) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "user_id": row.user_id,
            "title": row.title,
            "analysis_type": row.analysis_type,
            "status": row.status,
            "output_format": row.output_format,
            "request": self._safe_json_loads(row.request_json),
            "result": self._safe_json_loads(row.result_json),
            "html_content": row.html_content,
            "file_path": row.file_path,
            "error_message": row.error_message,
            "created_at": row.create_time,
            "completed_at": row.completed_at,
        }
