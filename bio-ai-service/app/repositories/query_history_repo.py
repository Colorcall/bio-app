"""Repository for bio_ai_query_history operations."""

from typing import List, Optional, Dict, Any
from datetime import datetime

from app.models.db.query_history import BioAiQueryHistory
from app.repositories.base_repo import BaseRepository


class QueryHistoryRepository(BaseRepository):
    """CRUD operations for query history with tenant isolation."""

    def save(
        self,
        tenant_id: int,
        user_id: int,
        datasource_id: str,
        natural_query: str,
        generated_sql: str = None,
        execution_result: str = None,
        row_count: int = None,
        execution_time_ms: int = None,
        status: str = "success",
        error_message: str = None,
    ) -> int:
        session = self.get_session()
        try:
            obj = BioAiQueryHistory(
                tenant_id=tenant_id,
                user_id=user_id,
                datasource_id=datasource_id,
                natural_query=natural_query,
                generated_sql=generated_sql,
                execution_result=execution_result,
                row_count=row_count,
                execution_time_ms=execution_time_ms,
                status=status,
                error_message=error_message,
                create_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            return obj.id
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def list_history(
        self,
        tenant_id: int,
        user_id: int = None,
        datasource_id: str = None,
        limit: int = 50,
        offset: int = 0,
    ) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            q = session.query(BioAiQueryHistory).filter(
                BioAiQueryHistory.tenant_id == tenant_id,
                BioAiQueryHistory.deleted == 0,
            )
            if user_id:
                q = q.filter(BioAiQueryHistory.user_id == user_id)
            if datasource_id:
                q = q.filter(BioAiQueryHistory.datasource_id == datasource_id)
            rows = q.order_by(BioAiQueryHistory.create_time.desc()).offset(offset).limit(limit).all()
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def update_feedback(self, history_id: int, tenant_id: int, feedback: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiQueryHistory)
                .filter(
                    BioAiQueryHistory.id == history_id,
                    BioAiQueryHistory.tenant_id == tenant_id,
                    BioAiQueryHistory.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            row.feedback = feedback
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def delete(self, history_id: int, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiQueryHistory)
                .filter(
                    BioAiQueryHistory.id == history_id,
                    BioAiQueryHistory.tenant_id == tenant_id,
                    BioAiQueryHistory.deleted == 0,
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

    @staticmethod
    def _to_dict(row: BioAiQueryHistory) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "user_id": row.user_id,
            "datasource_id": row.datasource_id,
            "natural_query": row.natural_query,
            "generated_sql": row.generated_sql,
            "execution_result": row.execution_result,
            "row_count": row.row_count,
            "execution_time_ms": row.execution_time_ms,
            "status": row.status,
            "error_message": row.error_message,
            "feedback": row.feedback,
            "created_at": row.create_time,
        }
