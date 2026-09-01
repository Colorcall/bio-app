"""
Wiki API — REST endpoints for the wiki sub-module.
"""

from typing import List, Optional

from fastapi import APIRouter, Depends, Query, File, UploadFile, Form

from app.core.auth import get_current_user, TokenPayload
from app.core.logging import get_logger
from app.core.response import CommonResult, ErrorCode
from app.services.wiki_service import get_wiki_service
from app.wiki.schemas import (
    WikiIngestRequest,
    WikiIngestResponse,
    WikiBatchIngestRequest,
    WikiQueryRequest,
    WikiQueryResponse,
    WikiPageSummary,
    WikiPageDetail,
    WikiPageUpdateRequest,
    WikiPageListRequest,
    WikiLintRequest,
    WikiLintResponse,
    WikiGraphResponse,
    WikiStatsResponse,
    WikiSearchRequest,
    WikiSearchResponse,
    WikiSearchHitSchema,
)

router = APIRouter()
logger = get_logger(__name__)


# ====== Ingest ======

@router.post("/wiki/ingest", response_model=CommonResult[WikiIngestResponse])
async def wiki_ingest(
    req: WikiIngestRequest,
    user: TokenPayload = Depends(get_current_user),
):
    """将知识来源摄入为Wiki页面"""
    try:
        service = get_wiki_service()
        result = await service.ingest_source(req, tenant_id=user.tenant_id, user_id=user.user_id)
        return CommonResult.success(data=result)
    except Exception as e:
        logger.error(f"Wiki ingest failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_INGEST_FAILED, str(e))


@router.post("/wiki/ingest/async")
async def wiki_ingest_async(
    req: WikiIngestRequest,
    user: TokenPayload = Depends(get_current_user),
):
    """异步摄入Wiki页面（通过JobQueue后台执行）"""
    try:
        from app.core.job_queue import get_job_queue
        job_queue = get_job_queue()
        job = await job_queue.create_and_enqueue(
            tenant_id=user.tenant_id,
            user_id=user.user_id,
            job_type="wiki_ingest",
            payload={
                "source_id": req.source_id,
                "source_type": req.source_type.value,
                "max_pages": req.max_pages,
                "title": req.title,
            },
        )
        return CommonResult.success(data={
            "job_id": job["id"],
            "status": "processing",
            "message": "Wiki摄入任务已提交",
        })
    except Exception as e:
        logger.error(f"Wiki async ingest failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_INGEST_FAILED, str(e))


@router.post("/wiki/ingest/file")
async def wiki_ingest_file(
    file: UploadFile = File(..., description="PDF, Word, or Markdown file"),
    title: Optional[str] = Form(None, description="Custom title for the wiki page"),
    max_pages: int = Form(5, ge=1, le=20, description="Max pages to generate"),
    user: TokenPayload = Depends(get_current_user),
):
    """上传文件并摄入为Wiki页面（支持PDF, Word, Markdown）"""
    import os
    import tempfile

    # Validate file extension
    allowed_ext = {".pdf", ".doc", ".docx", ".md", ".txt"}
    file_ext = os.path.splitext(file.filename or "")[1].lower()
    if file_ext not in allowed_ext:
        return CommonResult.error(
            ErrorCode.AI_WIKI_INGEST_FAILED,
            f"不支持的文件类型: {file_ext}。仅支持 PDF, Word (.doc/.docx), Markdown (.md), 纯文本 (.txt)"
        )

    try:
        # Save uploaded file to temp location
        with tempfile.NamedTemporaryFile(delete=False, suffix=file_ext) as tmp:
            content = await file.read()
            tmp.write(content)
            tmp_path = tmp.name

        # Extract text based on file type
        extracted_text = ""
        try:
            if file_ext == ".pdf":
                extracted_text = _extract_pdf_text(tmp_path)
            elif file_ext in {".doc", ".docx"}:
                extracted_text = _extract_word_text(tmp_path, file_ext)
            elif file_ext in {".md", ".txt"}:
                with open(tmp_path, "r", encoding="utf-8", errors="ignore") as f:
                    extracted_text = f.read()
        finally:
            # Clean up temp file
            try:
                os.unlink(tmp_path)
            except Exception:
                pass

        if not extracted_text or len(extracted_text.strip()) < 50:
            return CommonResult.error(
                ErrorCode.AI_WIKI_INGEST_FAILED,
                "文件内容为空或太短，无法生成Wiki页面"
            )

        # Create job for wiki page generation from extracted text
        from app.core.job_queue import get_job_queue
        job_queue = get_job_queue()
        job = await job_queue.create_and_enqueue(
            tenant_id=user.tenant_id,
            user_id=user.user_id,
            job_type="wiki_ingest_file",
            payload={
                "filename": file.filename,
                "content": extracted_text,
                "max_pages": max_pages,
                "title": title,
            },
        )
        return CommonResult.success(data={
            "job_id": job["id"],
            "status": "processing",
            "message": f"文件 '{file.filename}' 已上传，正在生成 Wiki 页面",
        })
    except Exception as e:
        logger.error(f"Wiki file ingest failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_INGEST_FAILED, str(e))


def _extract_pdf_text(file_path: str) -> str:
    """Extract text from PDF file"""
    try:
        import PyPDF2
        text_parts = []
        with open(file_path, "rb") as f:
            reader = PyPDF2.PdfReader(f)
            for page in reader.pages:
                text_parts.append(page.extract_text() or "")
        return "\n\n".join(text_parts)
    except ImportError:
        raise RuntimeError("PDF解析需要PyPDF2库，请安装: pip install PyPDF2")
    except Exception as e:
        raise RuntimeError(f"PDF解析失败: {e}")


def _extract_word_text(file_path: str, ext: str) -> str:
    """Extract text from Word document"""
    try:
        if ext == ".docx":
            from docx import Document
            doc = Document(file_path)
            paragraphs = [p.text for p in doc.paragraphs if p.text.strip()]
            return "\n\n".join(paragraphs)
        else:  # .doc
            # Try using antiword if available, otherwise extract raw
            import subprocess
            try:
                result = subprocess.run(
                    ["antiword", file_path],
                    capture_output=True,
                    text=True,
                    timeout=30
                )
                if result.returncode == 0:
                    return result.stdout
            except (subprocess.SubprocessError, FileNotFoundError):
                pass
            # Fallback: try python-docx2txt or just read as text
            try:
                import docx2txt
                return docx2txt.process(file_path)
            except ImportError:
                raise RuntimeError("Word文档解析需要python-docx库，请安装: pip install python-docx")
    except ImportError:
        raise RuntimeError("Word文档解析需要python-docx库，请安装: pip install python-docx")
    except Exception as e:
        raise RuntimeError(f"Word文档解析失败: {e}")


@router.post("/wiki/batch-ingest", response_model=CommonResult[List[WikiIngestResponse]])
async def wiki_batch_ingest(
    req: WikiBatchIngestRequest,
    user: TokenPayload = Depends(get_current_user),
):
    """批量摄入多个来源"""
    try:
        service = get_wiki_service()
        results = []
        for item in req.items:
            result = await service.ingest_source(item, tenant_id=user.tenant_id, user_id=user.user_id)
            results.append(result)
        return CommonResult.success(data=results)
    except Exception as e:
        logger.error(f"Wiki batch ingest failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_INGEST_FAILED, str(e))


@router.post("/wiki/reingest/{source_id}", response_model=CommonResult[WikiIngestResponse])
async def wiki_reingest(
    source_id: str,
    user: TokenPayload = Depends(get_current_user),
):
    """重新摄入已有来源"""
    try:
        service = get_wiki_service()
        result = await service.reingest_source(source_id, tenant_id=user.tenant_id, user_id=user.user_id)
        return CommonResult.success(data=result)
    except Exception as e:
        logger.error(f"Wiki reingest failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_INGEST_FAILED, str(e))


# ====== Query ======

@router.post("/wiki/query", response_model=CommonResult[WikiQueryResponse])
async def wiki_query(
    req: WikiQueryRequest,
    user: TokenPayload = Depends(get_current_user),
):
    """基于Wiki知识回答问题"""
    try:
        service = get_wiki_service()
        result = await service.query_wiki(req, tenant_id=user.tenant_id)
        return CommonResult.success(data=result)
    except Exception as e:
        logger.error(f"Wiki query failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_QUERY_FAILED, str(e))


# ====== Page CRUD ======

@router.get("/wiki/pages", response_model=CommonResult[List[WikiPageSummary]])
async def wiki_list_pages(
    category: Optional[str] = Query(None),
    status: Optional[str] = Query(None),
    keyword: Optional[str] = Query(None),
    page: int = Query(1, ge=1),
    page_size: int = Query(20, ge=1, le=100),
    user: TokenPayload = Depends(get_current_user),
):
    """列出Wiki页面"""
    try:
        service = get_wiki_service()
        req = WikiPageListRequest(
            category=category, status=status,
            keyword=keyword, page=page, page_size=page_size,
        )
        pages = service.list_pages(req, tenant_id=user.tenant_id)
        return CommonResult.success(data=pages)
    except Exception as e:
        logger.error(f"Wiki list pages failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_PAGE_NOT_FOUND, str(e))


@router.get("/wiki/pages/{page_id}", response_model=CommonResult[WikiPageDetail])
async def wiki_get_page(
    page_id: int,
    user: TokenPayload = Depends(get_current_user),
):
    """获取Wiki页面详情"""
    service = get_wiki_service()
    detail = service.get_page(page_id, tenant_id=user.tenant_id)
    if not detail:
        return CommonResult.error(ErrorCode.AI_WIKI_PAGE_NOT_FOUND, "Wiki页面不存在")
    return CommonResult.success(data=detail)


@router.get("/wiki/pages/by-slug/{slug}", response_model=CommonResult[WikiPageDetail])
async def wiki_get_page_by_slug(
    slug: str,
    user: TokenPayload = Depends(get_current_user),
):
    """通过slug获取Wiki页面详情"""
    service = get_wiki_service()
    detail = service.get_page_by_slug(slug, tenant_id=user.tenant_id)
    if not detail:
        return CommonResult.error(ErrorCode.AI_WIKI_PAGE_NOT_FOUND, "Wiki页面不存在")
    return CommonResult.success(data=detail)


@router.put("/wiki/pages/{page_id}", response_model=CommonResult[WikiPageDetail])
async def wiki_update_page(
    page_id: int,
    req: WikiPageUpdateRequest,
    user: TokenPayload = Depends(get_current_user),
):
    """更新Wiki页面"""
    service = get_wiki_service()
    detail = service.update_page(page_id, req, tenant_id=user.tenant_id, user_id=user.user_id)
    if not detail:
        return CommonResult.error(ErrorCode.AI_WIKI_PAGE_NOT_FOUND, "Wiki页面不存在")
    return CommonResult.success(data=detail)


@router.delete("/wiki/pages/{page_id}", response_model=CommonResult[bool])
async def wiki_delete_page(
    page_id: int,
    user: TokenPayload = Depends(get_current_user),
):
    """删除Wiki页面"""
    service = get_wiki_service()
    success = service.delete_page(page_id, tenant_id=user.tenant_id, user_id=user.user_id)
    if not success:
        return CommonResult.error(ErrorCode.AI_WIKI_PAGE_NOT_FOUND, "Wiki页面不存在")
    return CommonResult.success(data=True, msg="删除成功")


# ====== Graph ======

@router.get("/wiki/pages/{page_id}/graph", response_model=CommonResult[WikiGraphResponse])
async def wiki_page_graph(
    page_id: int,
    depth: int = Query(1, ge=1, le=3),
    user: TokenPayload = Depends(get_current_user),
):
    """获取Wiki页面关系图"""
    service = get_wiki_service()
    graph = service.get_page_graph(page_id, tenant_id=user.tenant_id, depth=depth)
    return CommonResult.success(data=graph)


# ====== Knowledge Graph (graphify-inspired) ======

from pydantic import BaseModel


class WikiGraphRebuildRequest(BaseModel):
    page_ids: Optional[List[int]] = None


@router.post("/wiki/graph/rebuild")
async def wiki_graph_rebuild(
    body: Optional[WikiGraphRebuildRequest] = None,
    sync: bool = Query(False, description="If true, wait for completion (use only with small page_ids)"),
    user: TokenPayload = Depends(get_current_user),
):
    """Re-extract concepts + relations for all (or selected) wiki pages via LLM.

    Populates bio_ai_wiki_concept, bio_ai_wiki_concept_link and augments
    bio_ai_wiki_link with graphify-style EXTRACTED/INFERRED/AMBIGUOUS labels.

    By default runs as a background job (returns job_id immediately) because
    LLM extraction takes ~10s/page and easily exceeds request timeouts.
    """
    try:
        page_ids = body.page_ids if body else None
        from app.wiki.graph_builder import get_wiki_graph_builder

        if sync:
            report = await get_wiki_graph_builder().rebuild(
                tenant_id=user.tenant_id, page_ids=page_ids
            )
            return CommonResult.success(data=report)

        # Background job
        from app.core.job_queue import get_job_queue
        job_queue = get_job_queue()
        job = await job_queue.create_and_enqueue(
            tenant_id=user.tenant_id,
            user_id=user.user_id,
            job_type="wiki_graph_rebuild",
            payload={"page_ids": page_ids},
        )
        return CommonResult.success(data={
            "job_id": job["id"],
            "status": "processing",
            "message": "Wiki graph rebuild job submitted",
        })
    except Exception as e:
        logger.exception(f"Wiki graph rebuild failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_INGEST_FAILED, str(e))


@router.post("/wiki/graph/analyze")
async def wiki_graph_analyze(user: TokenPayload = Depends(get_current_user)):
    """Run Louvain community detection + PageRank + god-node/surprising-connection analysis.

    Writes community_id / pagerank / degree back to bio_ai_wiki_page and
    bio_ai_wiki_concept. Returns stats & top insights.
    """
    try:
        from app.wiki.graph_analysis import get_wiki_graph_analyzer
        report = get_wiki_graph_analyzer().analyze(tenant_id=user.tenant_id)
        return CommonResult.success(data=report)
    except Exception as e:
        logger.exception(f"Wiki graph analyze failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_LINT_FAILED, str(e))


@router.get("/wiki/graph/data")
async def wiki_graph_data(user: TokenPayload = Depends(get_current_user)):
    """Return full page+concept graph as vis.js compatible JSON."""
    try:
        from app.wiki.graph_analysis import get_wiki_graph_analyzer
        data = get_wiki_graph_analyzer().get_graph_data(tenant_id=user.tenant_id)
        return CommonResult.success(data=data)
    except Exception as e:
        logger.exception(f"Wiki graph data failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_PAGE_NOT_FOUND, str(e))


@router.get("/wiki/graph/stats")
async def wiki_graph_stats(user: TokenPayload = Depends(get_current_user)):
    """God nodes, surprising cross-community connections, suggested questions."""
    try:
        from app.wiki.graph_analysis import get_wiki_graph_analyzer
        report = get_wiki_graph_analyzer().analyze(tenant_id=user.tenant_id)
        # Drop heavy node/edge counts already returned elsewhere
        return CommonResult.success(data={
            "nodes": report.get("nodes"),
            "edges": report.get("edges"),
            "communities": report.get("communities"),
            "pages": report.get("pages"),
            "concepts": report.get("concepts"),
            "god_nodes": report.get("god_nodes") or [],
            "surprising_connections": report.get("surprising_connections") or [],
            "suggested_questions": report.get("suggested_questions") or [],
        })
    except Exception as e:
        logger.exception(f"Wiki graph stats failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_PAGE_NOT_FOUND, str(e))


# ====== Lint ======

@router.post("/wiki/lint", response_model=CommonResult[WikiLintResponse])
async def wiki_lint(
    req: WikiLintRequest,
    user: TokenPayload = Depends(get_current_user),
):
    """运行Wiki维护检查"""
    try:
        service = get_wiki_service()
        result = await service.run_lint(req, tenant_id=user.tenant_id)
        return CommonResult.success(data=result)
    except Exception as e:
        logger.error(f"Wiki lint failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_LINT_FAILED, str(e))


# ====== Stats ======

@router.post("/wiki/promote/analysis/{report_id}")
async def wiki_promote_analysis(
    report_id: str,
    user: TokenPayload = Depends(get_current_user),
):
    """手动将分析结果提升为Wiki页面"""
    try:
        from app.repositories.analysis_result_repo import AnalysisResultRepository
        from app.repositories.wiki_repo import WikiRepository
        import json as _json

        ar_repo = AnalysisResultRepository()
        result = ar_repo.get(report_id, user.tenant_id)
        if not result:
            return CommonResult.error(ErrorCode.AI_WIKI_INGEST_FAILED, "分析结果不存在")

        wiki_repo = WikiRepository()
        slug = f"analysis-{report_id}"
        title = result.get("title") or f"分析报告 {report_id}"
        summary_text = (result.get("report_draft") or "")[:500]
        insights = result.get("insights") or []

        content_parts = [f"# {title}", summary_text]
        if insights:
            content_parts.append("## 关键发现")
            content_parts.extend(f"- {i}" for i in (insights if isinstance(insights, list) else []))
        content = "\n\n".join(content_parts)

        existing = wiki_repo.get_page_by_slug(slug, user.tenant_id)
        if existing:
            wiki_repo.update_page(existing["id"], user.tenant_id, {
                "content": content, "summary": summary_text,
            })
            page_id = existing["id"]
        else:
            page = wiki_repo.create_page(
                tenant_id=user.tenant_id, slug=slug, title=title,
                content=content, summary=summary_text,
                category="analysis", source_type="analysis",
                source_id=report_id, created_by=user.user_id,
            )
            page_id = page["id"]

        wiki_repo.log_operation(
            tenant_id=user.tenant_id, page_id=page_id,
            operation="manual_promote",
            detail=_json.dumps({"report_id": report_id}, ensure_ascii=False),
            operator_id=user.user_id, source="analysis",
        )
        return CommonResult.success(data={"page_id": page_id, "slug": slug})
    except Exception as e:
        logger.error(f"Wiki promote analysis failed: {e}")
        return CommonResult.error(ErrorCode.AI_WIKI_INGEST_FAILED, str(e))


@router.get("/wiki/stats", response_model=CommonResult[WikiStatsResponse])
async def wiki_stats(
    user: TokenPayload = Depends(get_current_user),
):
    """获取Wiki统计信息"""
    service = get_wiki_service()
    stats = service.get_stats(tenant_id=user.tenant_id)
    return CommonResult.success(data=stats)


# ====== Search (Phase 1: semantic + hybrid) ======

@router.post("/wiki/search", response_model=CommonResult[WikiSearchResponse])
async def wiki_search(
    req: WikiSearchRequest,
    user: TokenPayload = Depends(get_current_user),
):
    """混合搜索 Wiki 页面（向量 + 关键字 RRF 融合）。"""
    try:
        from app.wiki.search import get_wiki_search_engine
        engine = get_wiki_search_engine()
        hits = engine.search(
            query=req.query,
            tenant_id=user.tenant_id,
            top_k=req.top_k,
            category=req.category.value if req.category else None,
            status=req.status.value if req.status else None,
            min_score=req.min_score,
        )
        results = [
            WikiSearchHitSchema(
                page_id=h.page_id,
                title=h.title,
                slug=h.slug,
                summary=h.summary,
                category=h.category,
                score=h.score,
                match_type=h.match_type,
            )
            for h in hits
        ]

        # Phase 5: log usage
        try:
            from app.repositories.wiki_usage_repo import get_wiki_usage_repo
            get_wiki_usage_repo().log(
                tenant_id=user.tenant_id,
                feature="search",
                query=req.query,
                page_ids=[h.page_id for h in hits],
                top_score=float(hits[0].score) if hits else None,
                match_type=hits[0].match_type if hits else None,
                user_id=user.user_id,
            )
        except Exception as _e:
            logger.debug(f"Wiki search usage log failed (non-critical): {_e}")

        return CommonResult.success(data=WikiSearchResponse(
            query=req.query,
            total=len(results),
            results=results,
        ))
    except Exception as e:
        logger.error(f"Wiki search failed: {e}", exc_info=True)
        return CommonResult.error(ErrorCode.AI_WIKI_QUERY_FAILED, f"Wiki 搜索失败: {e}")


@router.get("/wiki/usage/stats", response_model=CommonResult[dict])
async def wiki_usage_stats(
    days: int = Query(30, ge=1, le=365),
    user: TokenPayload = Depends(get_current_user),
):
    """返回租户在过去 N 天的 Wiki 使用情况：总量/命中率/按功能/热门页面。"""
    try:
        from app.repositories.wiki_usage_repo import get_wiki_usage_repo
        data = get_wiki_usage_repo().stats(tenant_id=user.tenant_id, days=days)
        return CommonResult.success(data=data)
    except Exception as e:
        logger.error(f"Wiki usage stats failed: {e}", exc_info=True)
        return CommonResult.error(ErrorCode.INTERNAL_ERROR, str(e))


@router.post("/wiki/reindex", response_model=CommonResult[dict])
async def wiki_reindex(
    user: TokenPayload = Depends(get_current_user),
):
    """重建当前租户所有 active Wiki 页面的向量索引（管理员运维）。"""
    try:
        from app.services.wiki_service import get_wiki_service
        service = get_wiki_service()
        count = service.reindex_tenant(tenant_id=user.tenant_id)
        return CommonResult.success(data={"indexed": count, "tenant_id": user.tenant_id})
    except Exception as e:
        logger.error(f"Wiki reindex failed: {e}", exc_info=True)
        return CommonResult.error(ErrorCode.INTERNAL_ERROR, str(e))
