"""
Wiki Service — orchestration façade for all wiki operations.

Delegates to:
- WikiRepository for persistence
- WikiLLMProcessor for LLM calls
- WikiQueryEngine for search / graph
- WikiMaintenanceEngine for lint / stale detection
"""

import json
from typing import Any, Dict, List, Optional

from app.core.config import settings
from app.core.logging import get_logger
from app.core.tenant import TenantContext
from app.repositories.wiki_repo import WikiRepository
from app.wiki.llm_processor import get_wiki_llm_processor, WikiLLMProcessor
from app.wiki.query import WikiQueryEngine
from app.wiki.maintenance import WikiMaintenanceEngine
from app.wiki.schemas import (
    WikiIngestRequest,
    WikiIngestResponse,
    WikiQueryRequest,
    WikiQueryResponse,
    WikiPageSummary,
    WikiPageDetail,
    WikiPageUpdateRequest,
    WikiPageListRequest,
    WikiLintRequest,
    WikiLintResponse,
    WikiLintIssue,
    WikiGraphResponse,
    WikiStatsResponse,
    WikiSourceType,
)

logger = get_logger(__name__)


class WikiService:
    """Wiki service façade."""

    def __init__(self):
        self._repo = WikiRepository()
        self._llm: WikiLLMProcessor = get_wiki_llm_processor()
        self._query = WikiQueryEngine(repo=self._repo)
        self._maintenance = WikiMaintenanceEngine(repo=self._repo)

    # ---- Feature Flag Guard ----

    @staticmethod
    def _check_enabled():
        if not settings.wiki_enabled:
            from app.core.exceptions import BizException
            from app.core.response import ErrorCode
            raise BizException(ErrorCode.AI_WIKI_DISABLED, "Wiki模块未启用")

    # ---- Ingest ----

    async def ingest_source(
        self,
        req: WikiIngestRequest,
        tenant_id: int,
        user_id: int = None,
    ) -> WikiIngestResponse:
        """Ingest a single source into wiki pages via LLM."""
        self._check_enabled()

        # Fetch or use direct source content
        if req.source_type == WikiSourceType.FILE and req.content:
            # For file uploads, content is passed directly in the request
            source_content = req.content
        else:
            # Fetch source content from external source
            source_content = self._fetch_source_content(req.source_id, req.source_type.value, tenant_id)

        if not source_content:
            return WikiIngestResponse(message="无法获取来源内容，请检查来源ID、URL或文件内容是否正确")

        try:
            result = await self._llm.generate_pages_from_source(
                tenant_id=tenant_id,
                source_content=source_content,
                max_pages=req.max_pages,
            )
        except Exception as e:
            logger.error(f"Wiki ingest failed - LLM error: {e}")
            error_msg = str(e)
            if "401" in error_msg or "Unauthorized" in error_msg:
                return WikiIngestResponse(message="LLM API密钥无效或未设置，请联系管理员配置API密钥")
            elif "All providers failed" in error_msg:
                return WikiIngestResponse(message="所有LLM提供商均不可用，请检查网络连接或API配置")
            else:
                return WikiIngestResponse(message=f"页面生成失败: {error_msg[:100]}")

        page_ids: List[int] = []
        pages_created = 0
        pages_updated = 0

        pages = result.get("pages", [])
        for idx, page_data in enumerate(pages):
            slug = page_data.get("slug", "")
            if not slug:
                continue

            # Use custom title if provided (for first page only), else use generated title
            if idx == 0 and req.title:
                page_title = req.title
            else:
                page_title = page_data.get("title", slug)

            existing = self._repo.get_page_by_slug(slug, tenant_id)
            if existing:
                update_data: Dict[str, Any] = {
                    "content": page_data.get("content", ""),
                    "summary": page_data.get("summary", ""),
                    "tags_json": json.dumps(page_data.get("tags", []), ensure_ascii=False),
                }
                if req.title and idx == 0:
                    update_data["title"] = page_title
                self._repo.update_page(existing["id"], tenant_id, update_data)
                page_ids.append(existing["id"])
                pages_updated += 1
                self._index_page(existing["id"], tenant_id)
            else:
                new_page = self._repo.create_page(
                    tenant_id=tenant_id,
                    slug=slug,
                    title=page_title,
                    content=page_data.get("content", ""),
                    summary=page_data.get("summary", ""),
                    category=page_data.get("category", req.category.value if req.category else "concept"),
                    tags_json=json.dumps(page_data.get("tags", []), ensure_ascii=False),
                    source_type=req.source_type.value,
                    source_id=req.source_id,
                    created_by=user_id,
                )
                page_ids.append(new_page["id"])
                pages_created += 1
                self._index_page(new_page["id"], tenant_id)

            self._repo.log_operation(
                tenant_id=tenant_id,
                page_id=page_ids[-1],
                operation="ingest",
                detail=json.dumps({"source_id": req.source_id}, ensure_ascii=False),
                operator_id=user_id,
                source="api",
            )

        # Create links
        slug_to_id = {}
        for pid in page_ids:
            page = self._repo.get_page(pid, tenant_id)
            if page:
                slug_to_id[page["slug"]] = pid

        for link_data in result.get("links", []):
            from_id = slug_to_id.get(link_data.get("from_slug"))
            to_id = slug_to_id.get(link_data.get("to_slug"))
            if from_id and to_id and from_id != to_id:
                try:
                    self._repo.create_link(
                        tenant_id=tenant_id,
                        from_page_id=from_id,
                        to_page_id=to_id,
                        relation_type=link_data.get("relation_type", "related"),
                    )
                except Exception:
                    pass  # duplicate link — ignore

        return WikiIngestResponse(
            pages_created=pages_created,
            pages_updated=pages_updated,
            page_ids=page_ids,
            message=f"生成 {pages_created} 个新页面, 更新 {pages_updated} 个已有页面",
        )

    async def reingest_source(
        self,
        source_id: str,
        tenant_id: int,
        user_id: int = None,
    ) -> WikiIngestResponse:
        """Re-ingest a previously ingested source."""
        self._check_enabled()
        req = WikiIngestRequest(source_id=source_id, source_type="document")
        return await self.ingest_source(req, tenant_id, user_id)

    # ---- Query ----

    async def query_wiki(
        self,
        req: WikiQueryRequest,
        tenant_id: int,
    ) -> WikiQueryResponse:
        """Answer a question using wiki knowledge."""
        self._check_enabled()

        pages = self._query.search_for_context(
            tenant_id=tenant_id,
            keyword=req.question,
            category=req.category.value if req.category else None,
            max_pages=req.max_pages,
        )

        if not pages:
            return WikiQueryResponse(answer="暂未找到相关Wiki知识页面", sources=[], follow_ups=[])

        pages_context = "\n\n---\n\n".join(
            f"### {p['title']}\n{p.get('content', '')[:1500]}" for p in pages
        )

        answer = await self._llm.generate_answer(
            tenant_id=tenant_id,
            question=req.question,
            pages_context=pages_context,
        )

        follow_ups = await self._llm.suggest_followups(
            tenant_id=tenant_id,
            question=req.question,
            answer=answer,
        )

        sources = [
            WikiPageSummary(
                id=p["id"], slug=p["slug"], title=p["title"],
                summary=p.get("summary"),
            )
            for p in pages
        ]

        return WikiQueryResponse(answer=answer, sources=sources, follow_ups=follow_ups)

    # ---- Page CRUD ----

    def list_pages(self, req: WikiPageListRequest, tenant_id: int) -> List[WikiPageSummary]:
        self._check_enabled()
        return self._query.search_pages(
            tenant_id=tenant_id,
            keyword=req.keyword,
            category=req.category.value if req.category else None,
            status=req.status.value if req.status else None,
            page=req.page,
            page_size=req.page_size,
        )

    def get_page(self, page_id: int, tenant_id: int) -> Optional[WikiPageDetail]:
        self._check_enabled()
        return self._query.get_page_by_id(page_id, tenant_id)

    def get_page_by_slug(self, slug: str, tenant_id: int) -> Optional[WikiPageDetail]:
        self._check_enabled()
        return self._query.get_page_by_slug(slug, tenant_id)

    def update_page(self, page_id: int, req: WikiPageUpdateRequest, tenant_id: int, user_id: int = None) -> Optional[WikiPageDetail]:
        self._check_enabled()
        updates: Dict[str, Any] = {}
        if req.title is not None:
            updates["title"] = req.title
        if req.content is not None:
            updates["content"] = req.content
        if req.summary is not None:
            updates["summary"] = req.summary
        if req.category is not None:
            updates["category"] = req.category.value
        if req.tags is not None:
            updates["tags_json"] = json.dumps(req.tags, ensure_ascii=False)
        if req.status is not None:
            updates["status"] = req.status.value
        if req.slug is not None:
            updates["slug"] = req.slug

        if not updates:
            return self.get_page(page_id, tenant_id)

        updated = self._repo.update_page(page_id, tenant_id, updates)
        if not updated:
            return None

        self._repo.log_operation(
            tenant_id=tenant_id,
            page_id=page_id,
            operation="update",
            detail=json.dumps(list(updates.keys()), ensure_ascii=False),
            operator_id=user_id,
            source="api",
        )
        self._index_page(page_id, tenant_id)
        return self.get_page(page_id, tenant_id)

    def delete_page(self, page_id: int, tenant_id: int, user_id: int = None) -> bool:
        self._check_enabled()
        success = self._repo.delete_page(page_id, tenant_id)
        if success:
            self._repo.log_operation(
                tenant_id=tenant_id,
                page_id=page_id,
                operation="delete",
                operator_id=user_id,
                source="api",
            )
            self._unindex_page(page_id, tenant_id)
        return success

    # ---- Graph ----

    def get_page_graph(self, page_id: int, tenant_id: int, depth: int = 1) -> WikiGraphResponse:
        self._check_enabled()
        return self._query.get_page_graph(page_id, tenant_id, depth=depth)

    # ---- Lint / Maintenance ----

    async def run_lint(self, req: WikiLintRequest, tenant_id: int) -> WikiLintResponse:
        self._check_enabled()
        scope = req.scope or "all"
        issues = self._maintenance.run_all_checks(tenant_id, scope=scope)

        fixed_count = 0
        if req.fix:
            for issue in issues:
                if issue.auto_fixable and issue.issue_type == "broken_link" and issue.page_id:
                    # Auto-fix: delete broken outgoing links
                    out_links = self._repo.get_links_from(issue.page_id, tenant_id)
                    all_pages = self._repo.list_pages(tenant_id=tenant_id, limit=10000)
                    valid_ids = {p["id"] for p in all_pages}
                    for link in out_links:
                        if link["to_page_id"] not in valid_ids:
                            self._repo.delete_link(link["id"], tenant_id)
                            fixed_count += 1
                    issue.fixed = True

                elif issue.auto_fixable and issue.issue_type == "stale" and issue.page_id:
                    # Mark stale
                    self._repo.update_page(issue.page_id, tenant_id, {"status": "stale"})
                    issue.fixed = True
                    fixed_count += 1

        return WikiLintResponse(
            total_issues=len(issues),
            fixed_count=fixed_count,
            issues=issues,
        )

    # ---- Stats ----

    def get_stats(self, tenant_id: int) -> WikiStatsResponse:
        self._check_enabled()
        raw = self._repo.get_stats(tenant_id)
        return WikiStatsResponse(
            total_pages=raw.get("total_pages", 0),
            active_pages=raw.get("active_pages", 0),
            stale_pages=raw.get("stale_pages", 0),
            link_count=raw.get("link_count", 0),
            categories=raw.get("categories", {}),
        )

    # ---- Admin / Maintenance ----

    def reindex_tenant(self, tenant_id: int, batch_size: int = 100) -> int:
        """Reindex all active wiki pages for a tenant into the vector store.

        Returns the number of pages successfully indexed.
        """
        self._check_enabled()
        try:
            from app.wiki.vector_store import get_wiki_vector_store
            vs = get_wiki_vector_store()
            vs.ensure_collection()

            indexed = 0
            offset = 0
            while True:
                rows = self._repo.list_pages(
                    tenant_id=tenant_id,
                    status="active",
                    limit=batch_size,
                    offset=offset,
                )
                if not rows:
                    break
                for row in rows:
                    try:
                        tags: List[str] = []
                        try:
                            raw_tags = row.get("tags_json")
                            if raw_tags:
                                parsed = json.loads(raw_tags)
                                if isinstance(parsed, list):
                                    tags = [str(t) for t in parsed]
                        except Exception:
                            pass
                        row["tags"] = tags
                        if vs.upsert_page(row, tenant_id):
                            indexed += 1
                    except Exception as e:
                        logger.warning(f"Reindex page {row.get('id')} failed: {e}")
                offset += batch_size
                if len(rows) < batch_size:
                    break
            logger.info(f"Wiki reindex completed: tenant={tenant_id}, indexed={indexed}")
            return indexed
        except Exception as e:
            logger.error(f"Wiki reindex failed: {e}", exc_info=True)
            raise

    # ---- Internal Helpers ----

    def _index_page(self, page_id: int, tenant_id: int) -> None:
        """Embed and upsert the page into the wiki vector store (best-effort)."""
        try:
            from app.wiki.vector_store import get_wiki_vector_store
            row = self._repo.get_page(page_id, tenant_id)
            if not row:
                return
            # Parse tags from tags_json for better embedding context
            tags: List[str] = []
            try:
                raw_tags = row.get("tags_json")
                if raw_tags:
                    parsed = json.loads(raw_tags)
                    if isinstance(parsed, list):
                        tags = [str(t) for t in parsed]
            except Exception:
                pass
            row["tags"] = tags
            get_wiki_vector_store().upsert_page(row, tenant_id)
        except Exception as e:
            logger.warning(f"Wiki vector indexing failed (non-critical) for page {page_id}: {e}")

    def _unindex_page(self, page_id: int, tenant_id: int) -> None:
        """Remove the page from the wiki vector store (best-effort)."""
        try:
            from app.wiki.vector_store import get_wiki_vector_store
            get_wiki_vector_store().delete_page(page_id, tenant_id)
        except Exception as e:
            logger.warning(f"Wiki vector unindex failed (non-critical) for page {page_id}: {e}")

    @staticmethod
    def _fetch_source_content(source_id: str, source_type: str, tenant_id: int) -> Optional[str]:
        """Fetch raw text from the source. Phase 4 will implement full integration."""
        try:
            if source_type == WikiSourceType.DOCUMENT.value:
                from app.api.v1.db_service import db_get_document
                doc = db_get_document(source_id, tenant_id)
                if doc and doc.get("file_path"):
                    from pathlib import Path
                    from app.knowledge.loader import get_document_loader
                    loader = get_document_loader()
                    loaded = loader.load(doc["file_path"])
                    return loaded.content
            elif source_type == WikiSourceType.ANALYSIS.value:
                from app.repositories.analysis_result_repo import AnalysisResultRepository
                repo = AnalysisResultRepository()
                result = repo.get(source_id, tenant_id)
                if result:
                    parts = [result.get("title", ""), result.get("report_draft", "")]
                    insights = result.get("insights") or []
                    if isinstance(insights, list):
                        parts.extend(insights)
                    return "\n\n".join(p for p in parts if p)
            elif source_type == WikiSourceType.URL.value:
                # Fetch content from web URL
                import httpx
                from bs4 import BeautifulSoup
                try:
                    headers = {
                        "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
                    }
                    with httpx.Client(timeout=30, follow_redirects=True) as client:
                        resp = client.get(source_id, headers=headers)
                        resp.raise_for_status()
                        soup = BeautifulSoup(resp.text, "html.parser")
                        # Remove script and style elements
                        for script in soup(["script", "style"]):
                            script.decompose()
                        # Get text content
                        text = soup.get_text(separator="\n", strip=True)
                        # Clean up empty lines
                        lines = [line.strip() for line in text.splitlines() if line.strip()]
                        return "\n".join(lines[:5000])  # Limit to first 5000 lines
                except Exception as e:
                    logger.warning(f"Failed to fetch web content from {source_id}: {e}")
        except Exception as e:
            logger.warning(f"Failed to fetch source content: {e}")
        return None


# Singleton
_wiki_service: Optional[WikiService] = None


def get_wiki_service() -> WikiService:
    global _wiki_service
    if _wiki_service is None:
        _wiki_service = WikiService()
    return _wiki_service
