"""Repository for bio_ai_knowledge_base and bio_ai_document operations."""

from typing import List, Optional, Dict, Any
from datetime import datetime

from app.models.db.knowledge_base import BioAiKnowledgeBase
from app.models.db.document import BioAiDocument
from app.repositories.base_repo import BaseRepository


class KnowledgeRepository(BaseRepository):
    """CRUD operations for knowledge bases and documents with tenant isolation."""

    # ---- Knowledge Bases ----

    def create_kb(
        self, kb_id: str, tenant_id: int, name: str, description: str = None, created_by: int = None
    ) -> Dict[str, Any]:
        session = self.get_session()
        try:
            obj = BioAiKnowledgeBase(
                id=kb_id,
                tenant_id=tenant_id,
                name=name,
                description=description,
                document_count=0,
                chunk_count=0,
                created_by=created_by,
                create_time=datetime.now(),
                update_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            return self._kb_to_dict(obj)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get_kb(self, kb_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiKnowledgeBase)
                .filter(
                    BioAiKnowledgeBase.id == kb_id,
                    BioAiKnowledgeBase.tenant_id == tenant_id,
                    BioAiKnowledgeBase.deleted == 0,
                )
                .first()
            )
            return self._kb_to_dict(row) if row else None
        finally:
            session.close()

    def list_kbs(self, tenant_id: int) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiKnowledgeBase)
                .filter(BioAiKnowledgeBase.tenant_id == tenant_id, BioAiKnowledgeBase.deleted == 0)
                .order_by(BioAiKnowledgeBase.create_time.desc())
                .all()
            )
            return [self._kb_to_dict(r) for r in rows]
        finally:
            session.close()

    def update_kb(self, kb_id: str, tenant_id: int, updates: Dict[str, Any]) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiKnowledgeBase)
                .filter(
                    BioAiKnowledgeBase.id == kb_id,
                    BioAiKnowledgeBase.tenant_id == tenant_id,
                    BioAiKnowledgeBase.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            for field in ("name", "description", "document_count", "chunk_count"):
                if field in updates:
                    setattr(row, field, updates[field])
            row.update_time = datetime.now()
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def delete_kb(self, kb_id: str, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiKnowledgeBase)
                .filter(
                    BioAiKnowledgeBase.id == kb_id,
                    BioAiKnowledgeBase.tenant_id == tenant_id,
                    BioAiKnowledgeBase.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            row.deleted = 1
            row.update_time = datetime.now()
            # Soft-delete documents too
            session.query(BioAiDocument).filter(
                BioAiDocument.knowledge_base_id == kb_id,
                BioAiDocument.tenant_id == tenant_id,
            ).update({"deleted": 1})
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    # ---- Documents ----

    def create_doc(
        self,
        doc_id: str,
        tenant_id: int,
        knowledge_base_id: str,
        filename: str,
        file_type: str,
        file_size: int,
        file_path: str = None,
        created_by: int = None,
    ) -> Dict[str, Any]:
        session = self.get_session()
        try:
            obj = BioAiDocument(
                id=doc_id,
                tenant_id=tenant_id,
                knowledge_base_id=knowledge_base_id,
                filename=filename,
                file_type=file_type,
                file_size=file_size,
                file_path=file_path,
                status="pending",
                chunk_count=0,
                created_by=created_by,
                create_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            return self._doc_to_dict(obj)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get_doc(self, doc_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiDocument)
                .filter(
                    BioAiDocument.id == doc_id,
                    BioAiDocument.tenant_id == tenant_id,
                    BioAiDocument.deleted == 0,
                )
                .first()
            )
            return self._doc_to_dict(row) if row else None
        finally:
            session.close()

    def list_docs(self, knowledge_base_id: str, tenant_id: int) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiDocument)
                .filter(
                    BioAiDocument.knowledge_base_id == knowledge_base_id,
                    BioAiDocument.tenant_id == tenant_id,
                    BioAiDocument.deleted == 0,
                )
                .order_by(BioAiDocument.create_time.desc())
                .all()
            )
            return [self._doc_to_dict(r) for r in rows]
        finally:
            session.close()

    def update_doc(self, doc_id: str, tenant_id: int, updates: Dict[str, Any]) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiDocument)
                .filter(
                    BioAiDocument.id == doc_id,
                    BioAiDocument.tenant_id == tenant_id,
                    BioAiDocument.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            for field in ("status", "chunk_count", "error_message", "processed_at"):
                if field in updates:
                    setattr(row, field, updates[field])
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def delete_doc(self, doc_id: str, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiDocument)
                .filter(
                    BioAiDocument.id == doc_id,
                    BioAiDocument.tenant_id == tenant_id,
                    BioAiDocument.deleted == 0,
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

    # ---- Serialization ----

    @staticmethod
    def _kb_to_dict(row: BioAiKnowledgeBase) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "name": row.name,
            "description": row.description,
            "document_count": row.document_count,
            "chunk_count": row.chunk_count,
            "created_by": row.created_by,
            "created_at": row.create_time,
            "updated_at": row.update_time,
        }

    @staticmethod
    def _doc_to_dict(row: BioAiDocument) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "knowledge_base_id": row.knowledge_base_id,
            "filename": row.filename,
            "file_type": row.file_type,
            "file_size": row.file_size,
            "file_path": row.file_path,
            "status": row.status,
            "chunk_count": row.chunk_count,
            "error_message": row.error_message,
            "created_at": row.create_time,
            "processed_at": row.processed_at,
        }
