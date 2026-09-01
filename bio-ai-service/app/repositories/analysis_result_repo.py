"""Repository for bio_ai_analysis_result operations."""

from typing import List, Optional, Dict, Any
from datetime import datetime

from app.models.db.analysis_result import BioAiAnalysisResult
from app.repositories.base_repo import BaseRepository
from app.core.logging import get_logger

logger = get_logger(__name__)


class AnalysisResultRepository(BaseRepository):
    """CRUD operations for analysis results with tenant isolation."""

    # New columns added for Phase 1 (versioning, NL, concepts, soft delete)
    _NEW_COLUMNS = [
        ("parent_id", "VARCHAR(36)"),
        ("version", "INTEGER NOT NULL DEFAULT 1"),
        ("refinement_notes", "TEXT"),
        ("analysis_thread_id", "VARCHAR(36)"),
        ("custom_context", "TEXT"),
        ("output_style", "VARCHAR(16) DEFAULT 'detailed'"),
        ("custom_concepts_json", "TEXT"),
        ("deleted", "INTEGER NOT NULL DEFAULT 0"),
    ]

    def ensure_columns(self) -> None:
        """Add Phase 1 columns if they don't exist yet."""
        session = self.get_session()
        try:
            engine = session.bind
            from sqlalchemy import inspect as sa_inspect, text
            inspector = sa_inspect(engine)
            existing = {col["name"] for col in inspector.get_columns("bio_ai_analysis_result")}
            for col_name, col_type in self._NEW_COLUMNS:
                if col_name not in existing:
                    try:
                        session.execute(text(f"ALTER TABLE bio_ai_analysis_result ADD COLUMN {col_name} {col_type}"))
                        session.commit()
                        logger.info(f"Added column {col_name} to bio_ai_analysis_result")
                    except Exception as e:
                        session.rollback()
                        logger.warning(f"Failed to add column {col_name}: {e}")
        finally:
            session.close()

    def create(
        self,
        result_id: str,
        tenant_id: int,
        user_id: int = None,
        datasource_id: str = None,
        question: str = "",
        title: str = None,
        sql_text: str = None,
        data_json: Any = None,
        viz_json: Any = None,
        semantic_json: Any = None,
        sql_plan_json: Any = None,
        insights: Any = None,
        followups: Any = None,
        report_draft: str = None,
        skill_name: str = None,
        row_count: int = None,
        latency_ms: int = None,
        model_name: str = None,
        status: str = "completed",
        parent_id: str = None,
        version: int = 1,
        refinement_notes: str = None,
        analysis_thread_id: str = None,
        custom_context: str = None,
        output_style: str = "detailed",
        custom_concepts: Any = None,
    ) -> Dict[str, Any]:
        session = self.get_session()
        try:
            obj = BioAiAnalysisResult(
                id=result_id,
                tenant_id=tenant_id,
                user_id=user_id,
                datasource_id=datasource_id,
                question=question,
                title=title,
                sql_text=sql_text,
                data_json=self._safe_json_dumps(data_json),
                viz_json=self._safe_json_dumps(viz_json),
                semantic_json=self._safe_json_dumps(semantic_json),
                sql_plan_json=self._safe_json_dumps(sql_plan_json),
                insights_json=self._safe_json_dumps(insights),
                followups_json=self._safe_json_dumps(followups),
                report_draft=report_draft,
                skill_name=skill_name,
                row_count=row_count,
                latency_ms=latency_ms,
                model_name=model_name,
                status=status,
                create_time=datetime.now(),
                parent_id=parent_id,
                version=version,
                refinement_notes=refinement_notes,
                analysis_thread_id=analysis_thread_id,
                custom_context=custom_context,
                output_style=output_style,
                custom_concepts_json=self._safe_json_dumps(custom_concepts),
            )
            session.add(obj)
            session.commit()
            return self._to_dict(obj)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get(self, result_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiAnalysisResult)
                .filter(
                    BioAiAnalysisResult.id == result_id,
                    BioAiAnalysisResult.tenant_id == tenant_id,
                    BioAiAnalysisResult.deleted == 0,
                )
                .first()
            )
            return self._to_dict(row) if row else None
        finally:
            session.close()

    def list_by_user(
        self, tenant_id: int, user_id: int = None, limit: int = 50
    ) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            q = session.query(BioAiAnalysisResult).filter(
                BioAiAnalysisResult.tenant_id == tenant_id,
                BioAiAnalysisResult.deleted == 0,
            )
            if user_id is not None:
                q = q.filter(BioAiAnalysisResult.user_id == user_id)
            rows = (
                q.order_by(BioAiAnalysisResult.create_time.desc()).limit(limit).all()
            )
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def list_by_datasource(
        self, tenant_id: int, datasource_id: str, limit: int = 50
    ) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiAnalysisResult)
                .filter(
                    BioAiAnalysisResult.tenant_id == tenant_id,
                    BioAiAnalysisResult.datasource_id == datasource_id,
                    BioAiAnalysisResult.deleted == 0,
                )
                .order_by(BioAiAnalysisResult.create_time.desc())
                .limit(limit)
                .all()
            )
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def get_thread(self, thread_id: str, tenant_id: int) -> List[Dict[str, Any]]:
        """Get all analyses in a thread, ordered by version."""
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiAnalysisResult)
                .filter(
                    BioAiAnalysisResult.analysis_thread_id == thread_id,
                    BioAiAnalysisResult.tenant_id == tenant_id,
                    BioAiAnalysisResult.deleted == 0,
                )
                .order_by(BioAiAnalysisResult.version.asc())
                .all()
            )
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def get_history(self, result_id: str, tenant_id: int) -> List[Dict[str, Any]]:
        """Get analysis version history by walking parent_id chain."""
        session = self.get_session()
        try:
            # First find the root of the chain
            row = (
                session.query(BioAiAnalysisResult)
                .filter(
                    BioAiAnalysisResult.id == result_id,
                    BioAiAnalysisResult.tenant_id == tenant_id,
                    BioAiAnalysisResult.deleted == 0,
                )
                .first()
            )
            if not row:
                return []

            # Walk up to find root
            root = row
            while root.parent_id:
                parent = (
                    session.query(BioAiAnalysisResult)
                    .filter(
                        BioAiAnalysisResult.id == root.parent_id,
                        BioAiAnalysisResult.tenant_id == tenant_id,
                        BioAiAnalysisResult.deleted == 0,
                    )
                    .first()
                )
                if not parent:
                    break
                root = parent

            # If we have a thread_id, get all from thread
            if root.analysis_thread_id:
                return self.get_thread(root.analysis_thread_id, tenant_id)

            # Otherwise walk down via parent_id
            results = [self._to_dict(root)]
            current_id = root.id
            while True:
                child = (
                    session.query(BioAiAnalysisResult)
                    .filter(
                        BioAiAnalysisResult.parent_id == current_id,
                        BioAiAnalysisResult.tenant_id == tenant_id,
                        BioAiAnalysisResult.deleted == 0,
                    )
                    .order_by(BioAiAnalysisResult.version.asc())
                    .first()
                )
                if not child:
                    break
                results.append(self._to_dict(child))
                current_id = child.id
            return results
        finally:
            session.close()

    def delete(self, result_id: str, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiAnalysisResult)
                .filter(
                    BioAiAnalysisResult.id == result_id,
                    BioAiAnalysisResult.tenant_id == tenant_id,
                    BioAiAnalysisResult.deleted == 0,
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

    def _to_dict(self, row: BioAiAnalysisResult) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "user_id": row.user_id,
            "datasource_id": row.datasource_id,
            "question": row.question,
            "title": row.title,
            "sql_text": row.sql_text,
            "data": self._safe_json_loads(row.data_json),
            "viz": self._safe_json_loads(row.viz_json),
            "semantic": self._safe_json_loads(row.semantic_json),
            "sql_plan": self._safe_json_loads(row.sql_plan_json),
            "insights": self._safe_json_loads(row.insights_json),
            "followups": self._safe_json_loads(row.followups_json),
            "report_draft": row.report_draft,
            "skill_name": row.skill_name,
            "row_count": row.row_count,
            "latency_ms": row.latency_ms,
            "model_name": row.model_name,
            "status": row.status,
            "create_time": row.create_time,
            # Phase 1 fields
            "parent_id": getattr(row, "parent_id", None),
            "version": getattr(row, "version", 1),
            "refinement_notes": getattr(row, "refinement_notes", None),
            "analysis_thread_id": getattr(row, "analysis_thread_id", None),
            "custom_context": getattr(row, "custom_context", None),
            "output_style": getattr(row, "output_style", "detailed"),
            "custom_concepts": self._safe_json_loads(getattr(row, "custom_concepts_json", None)),
            "deleted": getattr(row, "deleted", 0),
        }
