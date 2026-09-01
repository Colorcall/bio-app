"""
Wiki JobQueue handlers — background tasks for wiki ingest, reingest,
periodic lint, and analysis-to-wiki promotion.

All handlers follow the JobHandler signature:
  (ctx: JobHandlerContext, progress: Callable) -> Dict[str, Any]
"""

import asyncio
import json
from typing import Any, Callable, Dict, Optional

from app.core.logging import get_logger

logger = get_logger(__name__)


def _get_event_loop():
    """Get or create an event loop for running async code in sync handler."""
    try:
        loop = asyncio.get_event_loop()
        if loop.is_closed():
            loop = asyncio.new_event_loop()
            asyncio.set_event_loop(loop)
    except RuntimeError:
        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)
    return loop


def wiki_ingest_handler(ctx, progress: Callable[[int, Optional[str]], None]) -> Dict[str, Any]:
    """Handle wiki_ingest job type — generate wiki pages from a source document."""
    from app.services.wiki_service import get_wiki_service
    from app.wiki.schemas import WikiIngestRequest, WikiSourceType

    payload = ctx.payload
    source_id = payload.get("source_id")
    source_type_str = payload.get("source_type", "document")
    max_pages = payload.get("max_pages", 5)
    title = payload.get("title")
    tenant_id = ctx.tenant_id
    user_id = payload.get("user_id")

    if not source_id:
        raise ValueError("payload.source_id is required")

    # Convert string to enum for type safety
    try:
        source_type = WikiSourceType(source_type_str)
    except ValueError:
        source_type = WikiSourceType.DOCUMENT

    progress(10, "正在获取来源内容...")

    svc = get_wiki_service()
    req = WikiIngestRequest(source_id=source_id, source_type=source_type, max_pages=max_pages, title=title)

    progress(30, "正在通过LLM生成Wiki页面...")

    loop = _get_event_loop()
    result = loop.run_until_complete(svc.ingest_source(req, tenant_id=tenant_id, user_id=user_id))

    progress(100, "Wiki摄入完成")

    return {
        "pages_created": result.pages_created,
        "pages_updated": result.pages_updated,
        "page_ids": result.page_ids,
        "message": result.message,
    }


def wiki_reingest_handler(ctx, progress: Callable[[int, Optional[str]], None]) -> Dict[str, Any]:
    """Handle wiki_reingest job type — re-generate pages for an existing source."""
    from app.services.wiki_service import get_wiki_service

    payload = ctx.payload
    source_id = payload.get("source_id")
    tenant_id = int(payload.get("tenant_id") or ctx.tenant_id)
    user_id = payload.get("user_id")

    if not source_id:
        raise ValueError("payload.source_id is required")

    progress(10, "正在重新摄入...")

    svc = get_wiki_service()
    loop = _get_event_loop()
    result = loop.run_until_complete(svc.reingest_source(source_id, tenant_id=tenant_id, user_id=user_id))

    progress(100, "重新摄入完成")

    return {
        "pages_created": result.pages_created,
        "pages_updated": result.pages_updated,
        "page_ids": result.page_ids,
    }


def wiki_lint_handler(ctx, progress: Callable[[int, Optional[str]], None]) -> Dict[str, Any]:
    """Handle wiki_lint job type — run periodic maintenance checks."""
    from app.services.wiki_service import get_wiki_service
    from app.wiki.schemas import WikiLintRequest

    payload = ctx.payload
    tenant_id = int(payload.get("tenant_id") or ctx.tenant_id)
    fix = payload.get("fix", False)
    scope = payload.get("scope", "all")

    progress(10, "正在执行Wiki维护检查...")

    svc = get_wiki_service()
    req = WikiLintRequest(fix=fix, scope=scope)
    loop = _get_event_loop()
    result = loop.run_until_complete(svc.run_lint(req, tenant_id=tenant_id))

    progress(100, "Wiki维护检查完成")

    return {
        "total_issues": result.total_issues,
        "fixed_count": result.fixed_count,
        "issues": [i.model_dump() for i in result.issues],
    }


def wiki_ingest_file_handler(ctx, progress: Callable[[int, Optional[str]], None]) -> Dict[str, Any]:
    """Handle wiki_ingest_file job — generate wiki pages from uploaded file content."""
    from app.services.wiki_service import get_wiki_service
    from app.wiki.schemas import WikiIngestRequest, WikiSourceType

    payload = ctx.payload
    filename = payload.get("filename", "uploaded_file")
    content = payload.get("content", "")
    max_pages = payload.get("max_pages", 5)
    title = payload.get("title")
    tenant_id = ctx.tenant_id
    user_id = payload.get("user_id")

    if not content or len(content.strip()) < 50:
        raise ValueError("文件内容为空或太短")

    progress(10, "正在处理文件内容...")

    # Use content as source_id (store first 100 chars as identifier)
    source_id = f"file:{filename}:{content[:100].strip().replace(chr(10), ' ')}"

    svc = get_wiki_service()

    # Store the content in a temporary way that the service can access
    # We'll pass the content directly to the ingest method
    progress(30, "正在通过LLM生成Wiki页面...")

    # Create ingest request with file content
    req = WikiIngestRequest(
        source_id=source_id,
        source_type=WikiSourceType.FILE,
        max_pages=max_pages,
        title=title or filename,
        content=content,  # Pass the extracted content
    )

    loop = _get_event_loop()
    result = loop.run_until_complete(svc.ingest_source(req, tenant_id=tenant_id, user_id=user_id))

    progress(100, "Wiki页面生成完成")

    return {
        "pages_created": result.pages_created,
        "pages_updated": result.pages_updated,
        "page_ids": result.page_ids,
        "message": f"从文件 '{filename}' 生成了 {result.pages_created} 个Wiki页面",
    }


def wiki_graph_rebuild_handler(ctx, progress: Callable[[int, Optional[str]], None]) -> Dict[str, Any]:
    """Handle wiki_graph_rebuild job — LLM concept & relation extraction across pages."""
    from app.wiki.graph_builder import get_wiki_graph_builder

    payload = ctx.payload
    tenant_id = ctx.tenant_id
    page_ids = payload.get("page_ids")

    progress(5, "正在准备 Wiki 图谱抽取...")
    loop = _get_event_loop()
    report = loop.run_until_complete(
        get_wiki_graph_builder().rebuild(tenant_id=tenant_id, page_ids=page_ids)
    )
    progress(80, "正在运行社区检测和中心性分析...")

    # Auto-trigger graph analyze after extraction so god/community metrics are fresh
    try:
        from app.wiki.graph_analysis import get_wiki_graph_analyzer
        stats = get_wiki_graph_analyzer().analyze(tenant_id=tenant_id)
        report["analysis"] = {
            "communities": stats.get("communities"),
            "god_nodes": [g.get("label") for g in (stats.get("god_nodes") or [])[:3]],
        }
    except Exception as e:
        logger.warning(f"post-rebuild analyze failed (non-critical): {e}")

    progress(100, "Wiki 图谱构建完成")
    return report


def wiki_graph_analyze_handler(ctx, progress: Callable[[int, Optional[str]], None]) -> Dict[str, Any]:
    """Handle wiki_graph_analyze job — run Louvain + PageRank without LLM calls."""
    from app.wiki.graph_analysis import get_wiki_graph_analyzer

    progress(10, "正在加载图谱...")
    stats = get_wiki_graph_analyzer().analyze(tenant_id=ctx.tenant_id)
    progress(100, "图谱分析完成")
    return stats


def register_wiki_handlers(job_queue) -> None:
    """Register all wiki job handlers with the given JobQueue."""
    from app.core.config import settings
    if not settings.wiki_enabled:
        logger.info("Wiki is disabled, skipping job handler registration")
        return

    job_queue.register_handler("wiki_ingest", wiki_ingest_handler)
    job_queue.register_handler("wiki_ingest_file", wiki_ingest_file_handler)
    job_queue.register_handler("wiki_reingest", wiki_reingest_handler)
    job_queue.register_handler("wiki_lint", wiki_lint_handler)
    job_queue.register_handler("wiki_graph_rebuild", wiki_graph_rebuild_handler)
    job_queue.register_handler("wiki_graph_analyze", wiki_graph_analyze_handler)
    logger.info("Wiki job handlers registered")
