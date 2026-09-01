"""Repository for bio_ai_wiki_page, bio_ai_wiki_link, bio_ai_wiki_operation_log."""

from typing import List, Optional, Dict, Any
from datetime import datetime

from sqlalchemy import func

from app.models.db.wiki_page import BioAiWikiPage
from app.models.db.wiki_link import BioAiWikiLink
from app.models.db.wiki_operation_log import BioAiWikiOperationLog
from app.repositories.base_repo import BaseRepository


class WikiRepository(BaseRepository):
    """CRUD operations for wiki entities with tenant isolation."""

    # ================================================================
    # Wiki Pages
    # ================================================================

    def create_page(
        self,
        tenant_id: int,
        slug: str,
        title: str,
        content: str = None,
        summary: str = None,
        category: str = None,
        tags_json: str = None,
        frontmatter_json: str = None,
        source_type: str = None,
        source_id: str = None,
        created_by: int = None,
    ) -> Dict[str, Any]:
        session = self.get_session()
        try:
            obj = BioAiWikiPage(
                tenant_id=tenant_id,
                slug=slug,
                title=title,
                content=content,
                summary=summary,
                category=category,
                tags_json=tags_json,
                frontmatter_json=frontmatter_json,
                source_type=source_type,
                source_id=source_id,
                created_by=created_by,
                create_time=datetime.now(),
                update_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            session.refresh(obj)
            return self._page_to_dict(obj)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get_page(self, page_id: int, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiWikiPage)
                .filter(
                    BioAiWikiPage.id == page_id,
                    BioAiWikiPage.tenant_id == tenant_id,
                    BioAiWikiPage.deleted == 0,
                )
                .first()
            )
            return self._page_to_dict(row) if row else None
        finally:
            session.close()

    def get_page_by_slug(self, slug: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiWikiPage)
                .filter(
                    BioAiWikiPage.slug == slug,
                    BioAiWikiPage.tenant_id == tenant_id,
                    BioAiWikiPage.deleted == 0,
                )
                .first()
            )
            return self._page_to_dict(row) if row else None
        finally:
            session.close()

    def list_pages(
        self,
        tenant_id: int,
        category: str = None,
        status: str = None,
        keyword: str = None,
        limit: int = 20,
        offset: int = 0,
    ) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            q = session.query(BioAiWikiPage).filter(
                BioAiWikiPage.tenant_id == tenant_id,
                BioAiWikiPage.deleted == 0,
            )
            if category:
                q = q.filter(BioAiWikiPage.category == category)
            if status:
                q = q.filter(BioAiWikiPage.status == status)
            if keyword:
                pattern = f"%{keyword}%"
                q = q.filter(
                    (BioAiWikiPage.title.like(pattern))
                    | (BioAiWikiPage.summary.like(pattern))
                )
            q = q.order_by(BioAiWikiPage.update_time.desc())
            rows = q.offset(offset).limit(limit).all()
            return [self._page_to_dict(r) for r in rows]
        finally:
            session.close()

    def update_page(self, page_id: int, tenant_id: int, updates: Dict[str, Any]) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiWikiPage)
                .filter(
                    BioAiWikiPage.id == page_id,
                    BioAiWikiPage.tenant_id == tenant_id,
                    BioAiWikiPage.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            allowed = (
                "title", "content", "summary", "category", "tags_json",
                "frontmatter_json", "status", "quality_score", "slug",
            )
            for field in allowed:
                if field in updates:
                    setattr(row, field, updates[field])
            row.version = (row.version or 1) + 1
            row.update_time = datetime.now()
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def delete_page(self, page_id: int, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiWikiPage)
                .filter(
                    BioAiWikiPage.id == page_id,
                    BioAiWikiPage.tenant_id == tenant_id,
                    BioAiWikiPage.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            row.deleted = 1
            row.update_time = datetime.now()
            # Soft-delete related links
            session.query(BioAiWikiLink).filter(
                BioAiWikiLink.tenant_id == tenant_id,
                (BioAiWikiLink.from_page_id == page_id) | (BioAiWikiLink.to_page_id == page_id),
            ).update({"deleted": 1}, synchronize_session="fetch")
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    # ================================================================
    # Wiki Links
    # ================================================================

    def create_link(
        self,
        tenant_id: int,
        from_page_id: int,
        to_page_id: int,
        relation_type: str = "related",
        confidence: float = None,
    ) -> Dict[str, Any]:
        session = self.get_session()
        try:
            obj = BioAiWikiLink(
                tenant_id=tenant_id,
                from_page_id=from_page_id,
                to_page_id=to_page_id,
                relation_type=relation_type,
                confidence=confidence,
                create_time=datetime.now(),
                update_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            session.refresh(obj)
            return self._link_to_dict(obj)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get_links_from(self, page_id: int, tenant_id: int) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiWikiLink)
                .filter(
                    BioAiWikiLink.from_page_id == page_id,
                    BioAiWikiLink.tenant_id == tenant_id,
                    BioAiWikiLink.deleted == 0,
                )
                .all()
            )
            return [self._link_to_dict(r) for r in rows]
        finally:
            session.close()

    def get_links_to(self, page_id: int, tenant_id: int) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiWikiLink)
                .filter(
                    BioAiWikiLink.to_page_id == page_id,
                    BioAiWikiLink.tenant_id == tenant_id,
                    BioAiWikiLink.deleted == 0,
                )
                .all()
            )
            return [self._link_to_dict(r) for r in rows]
        finally:
            session.close()

    def delete_link(self, link_id: int, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiWikiLink)
                .filter(
                    BioAiWikiLink.id == link_id,
                    BioAiWikiLink.tenant_id == tenant_id,
                    BioAiWikiLink.deleted == 0,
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

    def get_link_counts_batch(
        self,
        page_ids: List[int],
        tenant_id: int,
    ) -> Dict[int, Dict[str, int]]:
        """Get outgoing and incoming link counts for multiple pages.

        Returns: {page_id: {"outgoing": int, "incoming": int}}
        """
        from sqlalchemy import func

        session = self.get_session()
        try:
            # Outgoing links (from_page_id)
            outgoing = (
                session.query(BioAiWikiLink.from_page_id, func.count(BioAiWikiLink.id))
                .filter(
                    BioAiWikiLink.from_page_id.in_(page_ids),
                    BioAiWikiLink.tenant_id == tenant_id,
                    BioAiWikiLink.deleted == 0,
                )
                .group_by(BioAiWikiLink.from_page_id)
                .all()
            )

            # Incoming links (to_page_id)
            incoming = (
                session.query(BioAiWikiLink.to_page_id, func.count(BioAiWikiLink.id))
                .filter(
                    BioAiWikiLink.to_page_id.in_(page_ids),
                    BioAiWikiLink.tenant_id == tenant_id,
                    BioAiWikiLink.deleted == 0,
                )
                .group_by(BioAiWikiLink.to_page_id)
                .all()
            )

            result: Dict[int, Dict[str, int]] = {pid: {"outgoing": 0, "incoming": 0} for pid in page_ids}
            for pid, cnt in outgoing:
                result[pid]["outgoing"] = cnt
            for pid, cnt in incoming:
                result[pid]["incoming"] = cnt
            return result
        finally:
            session.close()

    # ================================================================
    # Operation Logs
    # ================================================================

    def log_operation(
        self,
        tenant_id: int,
        operation: str,
        page_id: int = None,
        detail: str = None,
        operator_id: int = None,
        source: str = "api",
    ) -> Dict[str, Any]:
        session = self.get_session()
        try:
            obj = BioAiWikiOperationLog(
                tenant_id=tenant_id,
                page_id=page_id,
                operation=operation,
                detail=detail,
                operator_id=operator_id,
                source=source,
                create_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            session.refresh(obj)
            return self._oplog_to_dict(obj)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def list_operations(
        self,
        tenant_id: int,
        page_id: int = None,
        operation: str = None,
        limit: int = 50,
    ) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            q = session.query(BioAiWikiOperationLog).filter(
                BioAiWikiOperationLog.tenant_id == tenant_id,
                BioAiWikiOperationLog.deleted == 0,
            )
            if page_id is not None:
                q = q.filter(BioAiWikiOperationLog.page_id == page_id)
            if operation:
                q = q.filter(BioAiWikiOperationLog.operation == operation)
            rows = q.order_by(BioAiWikiOperationLog.create_time.desc()).limit(limit).all()
            return [self._oplog_to_dict(r) for r in rows]
        finally:
            session.close()

    # ================================================================
    # Stats
    # ================================================================

    def get_stats(self, tenant_id: int) -> Dict[str, Any]:
        session = self.get_session()
        try:
            total = (
                session.query(func.count(BioAiWikiPage.id))
                .filter(BioAiWikiPage.tenant_id == tenant_id, BioAiWikiPage.deleted == 0)
                .scalar()
            ) or 0
            active = (
                session.query(func.count(BioAiWikiPage.id))
                .filter(
                    BioAiWikiPage.tenant_id == tenant_id,
                    BioAiWikiPage.deleted == 0,
                    BioAiWikiPage.status == "active",
                )
                .scalar()
            ) or 0
            stale = (
                session.query(func.count(BioAiWikiPage.id))
                .filter(
                    BioAiWikiPage.tenant_id == tenant_id,
                    BioAiWikiPage.deleted == 0,
                    BioAiWikiPage.status == "stale",
                )
                .scalar()
            ) or 0
            link_count = (
                session.query(func.count(BioAiWikiLink.id))
                .filter(BioAiWikiLink.tenant_id == tenant_id, BioAiWikiLink.deleted == 0)
                .scalar()
            ) or 0
            categories = (
                session.query(BioAiWikiPage.category, func.count(BioAiWikiPage.id))
                .filter(
                    BioAiWikiPage.tenant_id == tenant_id,
                    BioAiWikiPage.deleted == 0,
                    BioAiWikiPage.category.isnot(None),
                )
                .group_by(BioAiWikiPage.category)
                .all()
            )
            return {
                "total_pages": total,
                "active_pages": active,
                "stale_pages": stale,
                "link_count": link_count,
                "categories": {cat: cnt for cat, cnt in categories},
            }
        finally:
            session.close()

    # ================================================================
    # Serialization
    # ================================================================

    @staticmethod
    def _page_to_dict(row: BioAiWikiPage) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "slug": row.slug,
            "title": row.title,
            "content": row.content,
            "summary": row.summary,
            "category": row.category,
            "tags": BaseRepository._safe_json_loads(row.tags_json),
            "frontmatter": BaseRepository._safe_json_loads(row.frontmatter_json),
            "source_type": row.source_type,
            "source_id": row.source_id,
            "quality_score": row.quality_score,
            "view_count": row.view_count,
            "version": row.version,
            "status": row.status,
            "created_by": row.created_by,
            "last_refreshed_at": row.last_refreshed_at,
            "created_at": row.create_time,
            "updated_at": row.update_time,
        }

    @staticmethod
    def _link_to_dict(row: BioAiWikiLink) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "from_page_id": row.from_page_id,
            "to_page_id": row.to_page_id,
            "relation_type": row.relation_type,
            "confidence": row.confidence,
            "created_at": row.create_time,
        }

    @staticmethod
    def _oplog_to_dict(row: BioAiWikiOperationLog) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "page_id": row.page_id,
            "operation": row.operation,
            "detail": BaseRepository._safe_json_loads(row.detail),
            "operator_id": row.operator_id,
            "source": row.source,
            "created_at": row.create_time,
        }
