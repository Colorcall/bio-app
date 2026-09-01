"""
Wiki Knowledge-Graph Builder — graphify-inspired concept & relation extraction.

Pipeline per page:
    page → LLM extract(concepts[], relations[]) → upsert into
           bio_ai_wiki_concept + bio_ai_wiki_concept_link + bio_ai_wiki_link

Every relation carries a confidence label: EXTRACTED | INFERRED | AMBIGUOUS
— borrowed directly from graphify's trust-building convention.

The output is a bipartite graph: pages ↔ concepts, plus page ↔ page relations.
`graph_analysis.py` then runs community detection and centrality on it.
"""

from __future__ import annotations

import json
import re
import time
from dataclasses import dataclass, field
from typing import Dict, List, Optional, Tuple

from sqlalchemy import text

from app.core.logging import get_logger
from app.repositories.base_repo import BaseRepository
from app.repositories.wiki_repo import WikiRepository
from app.models.db import BioAiWikiConcept, BioAiWikiConceptLink, BioAiWikiLink

logger = get_logger(__name__)


# ---------------- Data classes ----------------


@dataclass
class ExtractedConcept:
    name: str
    concept_type: str = "concept"  # species|law|organization|location|concept|person|event
    aliases: List[str] = field(default_factory=list)
    confidence: str = "EXTRACTED"
    evidence: Optional[str] = None

    @property
    def normalized(self) -> str:
        return _normalize(self.name)


@dataclass
class ExtractedRelation:
    """A page→page relationship hint (by target concept name or title)."""
    target_title: str
    relation: str = "related"  # related|parent|see_also|contradicts|references
    confidence: str = "INFERRED"
    evidence: Optional[str] = None


# ---------------- Normalization ----------------

_CLEAN_RE = re.compile(r"\s+")


def _normalize(s: str) -> str:
    return _CLEAN_RE.sub("", (s or "").strip().lower())


# ---------------- Extraction Prompt ----------------

_EXTRACT_PROMPT = """你是一个生物多样性 / 生态政策领域的知识图谱构建助手。请从下面这篇 Wiki 页面中抽取：

1. **concepts**: 本页提到的关键实体/概念（去重）。每个概念必须给出：
   - `name`: 规范名称（使用文中最完整的表述）
   - `type`: 下列之一 `species|law|organization|location|concept|person|event`
   - `aliases`: 别名/缩写数组，可为空
   - `confidence`: `EXTRACTED`(直接出现) / `INFERRED`(由上下文推断) / `AMBIGUOUS`(不确定)

2. **relations**: 本页与其他 Wiki 页面的关系提示，每条包含：
   - `target_title`: 目标页面标题（完整中文名）
   - `relation`: `parent|see_also|related|contradicts|references`
   - `confidence`: `EXTRACTED|INFERRED|AMBIGUOUS`
   - `evidence`: 一句支持该关系的原文（最多 120 字）

**重要约束**：
- 只返回 JSON，不要任何额外文字
- concepts 控制在 6–15 个；挑最重要的
- relations 只列在下列候选页面中存在的 target
- 所有文本保持原语言

**候选页面标题列表（仅可从中选 target_title）**：
{known_titles}

**本页内容**：
标题：{title}
分类：{category}
内容：
{content}

现在返回 JSON：
```json
{{"concepts": [...], "relations": [...]}}
```
"""


# ---------------- Repository helpers ----------------


class WikiGraphRepository(BaseRepository):
    """Concept + concept-link CRUD."""

    # Concept upsert
    def upsert_concept(
        self,
        tenant_id: int,
        name: str,
        concept_type: str,
        aliases: List[str],
        confidence: str,
        description: Optional[str] = None,
    ) -> int:
        session = self.get_session()
        try:
            norm = _normalize(name)
            if not norm:
                return 0
            existing = (
                session.query(BioAiWikiConcept)
                .filter(
                    BioAiWikiConcept.tenant_id == tenant_id,
                    BioAiWikiConcept.normalized_name == norm,
                    BioAiWikiConcept.deleted == 0,
                )
                .first()
            )
            if existing:
                # merge aliases
                cur = []
                try:
                    cur = json.loads(existing.aliases_json or "[]")
                except Exception:
                    cur = []
                merged = list({*cur, *aliases}) if aliases else cur
                existing.aliases_json = json.dumps(merged, ensure_ascii=False)
                if concept_type and existing.concept_type == "concept" and concept_type != "concept":
                    existing.concept_type = concept_type
                if description and not existing.description:
                    existing.description = description[:1000]
                session.commit()
                return existing.id

            obj = BioAiWikiConcept(
                tenant_id=tenant_id,
                name=name[:256],
                normalized_name=norm[:256],
                concept_type=concept_type or "concept",
                aliases_json=json.dumps(aliases or [], ensure_ascii=False),
                description=(description or "")[:1000] or None,
                confidence={"EXTRACTED": 1.0, "INFERRED": 0.7, "AMBIGUOUS": 0.4}.get(confidence, 0.5),
                degree=0,
            )
            session.add(obj)
            session.commit()
            session.refresh(obj)
            return obj.id
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def upsert_concept_link(
        self,
        tenant_id: int,
        page_id: int,
        concept_id: int,
        relation: str = "mentions",
        confidence: str = "EXTRACTED",
        evidence: Optional[str] = None,
    ) -> int:
        session = self.get_session()
        try:
            existing = (
                session.query(BioAiWikiConceptLink)
                .filter(
                    BioAiWikiConceptLink.tenant_id == tenant_id,
                    BioAiWikiConceptLink.page_id == page_id,
                    BioAiWikiConceptLink.concept_id == concept_id,
                    BioAiWikiConceptLink.relation == relation,
                    BioAiWikiConceptLink.deleted == 0,
                )
                .first()
            )
            if existing:
                if evidence and not existing.evidence:
                    existing.evidence = evidence[:512]
                session.commit()
                return existing.id
            obj = BioAiWikiConceptLink(
                tenant_id=tenant_id,
                page_id=page_id,
                concept_id=concept_id,
                relation=relation,
                confidence=confidence,
                weight=1.0,
                evidence=(evidence or "")[:512] or None,
            )
            session.add(obj)
            session.commit()
            session.refresh(obj)
            return obj.id
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def upsert_page_link(
        self,
        tenant_id: int,
        from_page_id: int,
        to_page_id: int,
        relation_type: str,
        confidence_label: str,
        evidence: Optional[str] = None,
        source: str = "graph_builder",
    ) -> int:
        """Upsert into bio_ai_wiki_link (page↔page edge)."""
        session = self.get_session()
        try:
            existing = (
                session.query(BioAiWikiLink)
                .filter(
                    BioAiWikiLink.tenant_id == tenant_id,
                    BioAiWikiLink.from_page_id == from_page_id,
                    BioAiWikiLink.to_page_id == to_page_id,
                    BioAiWikiLink.deleted == 0,
                )
                .first()
            )
            conf_num = {"EXTRACTED": 1.0, "INFERRED": 0.7, "AMBIGUOUS": 0.4}.get(confidence_label, 0.5)
            if existing:
                # Only upgrade (never downgrade) relation/confidence
                if existing.relation_type == "related" and relation_type != "related":
                    existing.relation_type = relation_type
                if (existing.confidence or 0) < conf_num:
                    existing.confidence = conf_num
                if evidence and not existing.evidence:
                    existing.evidence = evidence[:512]
                if not existing.source:
                    existing.source = source
                if not existing.confidence_label:
                    existing.confidence_label = confidence_label
                session.commit()
                return existing.id
            obj = BioAiWikiLink(
                tenant_id=tenant_id,
                from_page_id=from_page_id,
                to_page_id=to_page_id,
                relation_type=relation_type,
                confidence=conf_num,
                source=source,
                confidence_label=confidence_label,
                evidence=(evidence or "")[:512] or None,
            )
            session.add(obj)
            session.commit()
            session.refresh(obj)
            return obj.id
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def recompute_concept_degrees(self, tenant_id: int) -> int:
        """Recalculate concept.degree = count of active concept_links."""
        session = self.get_session()
        try:
            session.execute(text(
                """
                UPDATE bio_ai_wiki_concept c
                SET degree = (
                    SELECT COUNT(DISTINCT page_id)
                    FROM bio_ai_wiki_concept_link l
                    WHERE l.concept_id = c.id AND l.tenant_id = c.tenant_id AND l.deleted = 0
                )
                WHERE c.tenant_id = :t AND c.deleted = 0
                """
            ), {"t": tenant_id})
            session.commit()
            return 1
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()


# ---------------- Builder ----------------


class WikiGraphBuilder:
    """Extracts concepts + relations from wiki pages via LLM, persists into graph tables."""

    def __init__(self):
        self._repo = WikiRepository()
        self._graph_repo = WikiGraphRepository()

    # -- Public --

    async def rebuild(self, tenant_id: int, page_ids: Optional[List[int]] = None) -> Dict:
        """Rebuild (incremental upsert) graph for the given pages or all pages."""
        started = time.time()
        all_pages = self._repo.list_pages(tenant_id=tenant_id, status=None, limit=10000)
        pages = [p for p in all_pages if (page_ids is None or p["id"] in page_ids)]
        if not pages:
            return {"tenant_id": tenant_id, "pages": 0, "concepts": 0, "relations": 0, "errors": 0}

        title_to_id = {p["title"]: p["id"] for p in all_pages if p.get("title")}
        title_list = sorted(title_to_id.keys())

        concept_count = 0
        relation_count = 0
        errors = 0
        concept_ids_seen: Dict[str, int] = {}  # normalized → id

        for page in pages:
            try:
                concepts, relations = await self._extract_for_page(page, title_list)

                # Persist concepts
                for c in concepts:
                    cid = concept_ids_seen.get(c.normalized)
                    if cid is None:
                        cid = self._graph_repo.upsert_concept(
                            tenant_id=tenant_id,
                            name=c.name,
                            concept_type=c.concept_type,
                            aliases=c.aliases,
                            confidence=c.confidence,
                        )
                        concept_ids_seen[c.normalized] = cid
                    if cid:
                        self._graph_repo.upsert_concept_link(
                            tenant_id=tenant_id,
                            page_id=page["id"],
                            concept_id=cid,
                            relation="mentions",
                            confidence=c.confidence,
                            evidence=c.evidence,
                        )
                        concept_count += 1

                # Persist page→page relations
                for r in relations:
                    target_id = title_to_id.get(r.target_title)
                    if not target_id or target_id == page["id"]:
                        continue
                    self._graph_repo.upsert_page_link(
                        tenant_id=tenant_id,
                        from_page_id=page["id"],
                        to_page_id=target_id,
                        relation_type=r.relation,
                        confidence_label=r.confidence,
                        evidence=r.evidence,
                    )
                    relation_count += 1

            except Exception as e:
                errors += 1
                logger.exception(f"Graph rebuild failed for page {page.get('id')}: {e}")

        # Refresh concept degrees
        try:
            self._graph_repo.recompute_concept_degrees(tenant_id)
        except Exception as e:
            logger.warning(f"concept degree recompute failed: {e}")

        return {
            "tenant_id": tenant_id,
            "pages": len(pages),
            "concepts": concept_count,
            "relations": relation_count,
            "errors": errors,
            "took_seconds": round(time.time() - started, 2),
        }

    # -- Extraction core --

    async def _extract_for_page(
        self, page: Dict, title_list: List[str]
    ) -> Tuple[List[ExtractedConcept], List[ExtractedRelation]]:
        """Call LLM and parse. Falls back to heuristic extraction on failure."""
        title = page.get("title") or ""
        category = page.get("category") or ""
        content = (page.get("content") or "")[:3500]  # budget for context window

        # Build prompt
        known = "\n".join(f"- {t}" for t in title_list if t != title)[:3000]
        prompt = _EXTRACT_PROMPT.format(
            known_titles=known or "（无）",
            title=title,
            category=category,
            content=content,
        )
        try:
            data = await self._llm_json(prompt)
            concepts = [_as_concept(x) for x in (data.get("concepts") or [])]
            relations = [_as_relation(x) for x in (data.get("relations") or [])]
            # Drop invalid
            concepts = [c for c in concepts if c and c.name]
            relations = [r for r in relations if r and r.target_title]
            return concepts, relations
        except Exception as e:
            logger.warning(f"LLM extraction failed for page {page.get('id')}: {e}; using heuristic fallback")
            return self._heuristic_fallback(page, title_list), []

    async def _llm_json(self, prompt: str) -> Dict:
        """Call LLM with JSON response_format; strip code fences; return dict."""
        from app.core.model_gateway import get_model_gateway
        from app.core.model_router import TaskType

        messages = [
            {"role": "system", "content": "你是严格遵循 JSON 输出协议的知识图谱抽取器。必须返回可解析的 JSON 对象。"},
            {"role": "user", "content": prompt},
        ]
        try:
            result = await get_model_gateway().chat_completion(
                tenant_id=1,
                messages=messages,
                task_type=TaskType.CHAT,
                temperature=0.1,
                max_tokens=2048,
                response_format={"type": "json_object"},
            )
            raw = result.content or "{}"
        except Exception:
            # Fallback without response_format (some providers error out)
            result = await get_model_gateway().chat_completion(
                tenant_id=1,
                messages=messages,
                task_type=TaskType.CHAT,
                temperature=0.1,
                max_tokens=2048,
            )
            raw = result.content or "{}"
        return _extract_json(raw)

    # -- Fallback --

    def _heuristic_fallback(self, page: Dict, title_list: List[str]) -> List[ExtractedConcept]:
        """Extract concepts from tags + title words when LLM is unavailable."""
        out: List[ExtractedConcept] = []
        seen = set()
        # From tags
        try:
            tags = json.loads(page.get("tags_json") or "[]") or []
        except Exception:
            tags = []
        for t in tags:
            if not t or len(t) < 2:
                continue
            norm = _normalize(t)
            if norm in seen:
                continue
            seen.add(norm)
            out.append(ExtractedConcept(name=str(t), concept_type="concept", confidence="EXTRACTED"))
        return out[:10]


# ---------------- JSON utilities ----------------


_JSON_BLOCK_RE = re.compile(r"```(?:json)?\s*(.*?)```", re.DOTALL)


def _extract_json(s: str) -> Dict:
    """Pull a JSON object out of arbitrary LLM output."""
    s = (s or "").strip()
    m = _JSON_BLOCK_RE.search(s)
    if m:
        s = m.group(1).strip()
    # Take from first `{` to last `}`
    a, b = s.find("{"), s.rfind("}")
    if a >= 0 and b > a:
        s = s[a : b + 1]
    try:
        return json.loads(s)
    except Exception:
        return {}


def _as_concept(x: Dict) -> Optional[ExtractedConcept]:
    if not isinstance(x, dict):
        return None
    name = (x.get("name") or "").strip()
    if not name:
        return None
    ctype = (x.get("type") or "concept").strip().lower()
    if ctype not in {"species", "law", "organization", "location", "concept", "person", "event"}:
        ctype = "concept"
    conf = (x.get("confidence") or "EXTRACTED").strip().upper()
    if conf not in {"EXTRACTED", "INFERRED", "AMBIGUOUS"}:
        conf = "EXTRACTED"
    aliases = x.get("aliases") or []
    if isinstance(aliases, str):
        aliases = [aliases]
    aliases = [str(a).strip() for a in aliases if str(a).strip()][:10]
    return ExtractedConcept(
        name=name[:256],
        concept_type=ctype,
        aliases=aliases,
        confidence=conf,
        evidence=(x.get("evidence") or None),
    )


def _as_relation(x: Dict) -> Optional[ExtractedRelation]:
    if not isinstance(x, dict):
        return None
    tgt = (x.get("target_title") or x.get("target") or "").strip()
    if not tgt:
        return None
    rel = (x.get("relation") or "related").strip().lower()
    if rel not in {"parent", "see_also", "related", "contradicts", "references"}:
        rel = "related"
    conf = (x.get("confidence") or "INFERRED").strip().upper()
    if conf not in {"EXTRACTED", "INFERRED", "AMBIGUOUS"}:
        conf = "INFERRED"
    return ExtractedRelation(
        target_title=tgt[:256],
        relation=rel,
        confidence=conf,
        evidence=(x.get("evidence") or None),
    )


# ---------------- Singleton ----------------


_builder: Optional[WikiGraphBuilder] = None


def get_wiki_graph_builder() -> WikiGraphBuilder:
    global _builder
    if _builder is None:
        _builder = WikiGraphBuilder()
    return _builder
