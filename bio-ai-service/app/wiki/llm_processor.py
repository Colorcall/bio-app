"""
Wiki LLM Processor — all LLM interactions for the wiki module.

Every call goes through ModelGateway.chat_completion() for routing,
fallback, audit, and token accounting.
"""

import json
from typing import Any, Dict, List, Optional

from app.core.logging import get_logger
from app.core.model_gateway import get_model_gateway, ChatCompletionResult
from app.core.model_router import TaskType
from app.wiki.constants import (
    PAGE_GENERATION_SYSTEM,
    PAGE_GENERATION_USER,
    SUMMARIZE_SYSTEM,
    SUMMARIZE_USER,
    ANSWER_SYSTEM,
    ANSWER_USER,
    FOLLOWUP_SYSTEM,
    FOLLOWUP_USER,
    LINT_SYSTEM,
    LINT_USER,
    MAX_CONTENT_FOR_GENERATION,
    MAX_CONTENT_FOR_LINT,
    MAX_PAGES_CONTEXT_FOR_ANSWER,
)

logger = get_logger(__name__)


def _safe_parse_json(text: str) -> Any:
    """Try to parse JSON from LLM response, handling markdown fences."""
    text = text.strip()
    # Strip markdown code fences
    if text.startswith("```"):
        lines = text.split("\n")
        # Remove first and last fence lines
        lines = [l for l in lines if not l.strip().startswith("```")]
        text = "\n".join(lines).strip()
    try:
        return json.loads(text)
    except json.JSONDecodeError:
        # Try to find JSON within the text
        start = text.find("{")
        end = text.rfind("}") + 1
        if start >= 0 and end > start:
            try:
                return json.loads(text[start:end])
            except json.JSONDecodeError:
                pass
        # Try array
        start = text.find("[")
        end = text.rfind("]") + 1
        if start >= 0 and end > start:
            try:
                return json.loads(text[start:end])
            except json.JSONDecodeError:
                pass
    return None


class WikiLLMProcessor:
    """Stateless LLM processor for wiki operations."""

    def __init__(self):
        self._gateway = get_model_gateway()

    async def generate_pages_from_source(
        self,
        tenant_id: int,
        source_content: str,
        max_pages: int = 5,
    ) -> Dict[str, Any]:
        """Generate wiki pages from raw source content.

        Returns dict with 'pages' and 'links' keys, or empty structure on failure.
        """
        truncated = source_content[:MAX_CONTENT_FOR_GENERATION]
        messages = [
            {"role": "system", "content": PAGE_GENERATION_SYSTEM},
            {"role": "user", "content": PAGE_GENERATION_USER.format(
                max_pages=max_pages,
                source_content=truncated,
            )},
        ]

        result: ChatCompletionResult = await self._gateway.chat_completion(
            tenant_id=tenant_id,
            messages=messages,
            task_type=TaskType.CHAT,
            temperature=0.3,
            max_tokens=4096,
        )

        parsed = _safe_parse_json(result.content)
        if parsed and isinstance(parsed, dict) and "pages" in parsed:
            return parsed

        # If parsing failed but we got content, the LLM didn't return valid JSON
        if result.content and len(result.content) > 50:
            logger.warning(f"WikiLLMProcessor: LLM response parsing failed. Content preview: {result.content[:200]}")
        raise Exception(f"LLM响应解析失败，返回内容格式不正确")

    async def generate_summary(
        self,
        tenant_id: int,
        title: str,
        content: str,
    ) -> str:
        """Generate a one-sentence summary for a wiki page."""
        messages = [
            {"role": "system", "content": SUMMARIZE_SYSTEM},
            {"role": "user", "content": SUMMARIZE_USER.format(
                title=title,
                content=content[:MAX_CONTENT_FOR_LINT],
            )},
        ]

        result: ChatCompletionResult = await self._gateway.chat_completion(
            tenant_id=tenant_id,
            messages=messages,
            task_type=TaskType.CHAT,
            temperature=0.3,
            max_tokens=256,
        )
        return result.content.strip()

    async def generate_answer(
        self,
        tenant_id: int,
        question: str,
        pages_context: str,
    ) -> str:
        """Generate an answer based on wiki page content."""
        truncated_context = pages_context[:MAX_PAGES_CONTEXT_FOR_ANSWER]
        messages = [
            {"role": "system", "content": ANSWER_SYSTEM},
            {"role": "user", "content": ANSWER_USER.format(
                question=question,
                pages_context=truncated_context,
            )},
        ]

        result: ChatCompletionResult = await self._gateway.chat_completion(
            tenant_id=tenant_id,
            messages=messages,
            task_type=TaskType.CHAT,
            temperature=0.5,
            max_tokens=2048,
        )
        return result.content.strip()

    async def suggest_followups(
        self,
        tenant_id: int,
        question: str,
        answer: str,
    ) -> List[str]:
        """Suggest follow-up questions after a wiki answer."""
        messages = [
            {"role": "system", "content": FOLLOWUP_SYSTEM},
            {"role": "user", "content": FOLLOWUP_USER.format(
                question=question,
                answer=answer[:2000],
            )},
        ]

        result: ChatCompletionResult = await self._gateway.chat_completion(
            tenant_id=tenant_id,
            messages=messages,
            task_type=TaskType.CHAT,
            temperature=0.7,
            max_tokens=512,
        )

        parsed = _safe_parse_json(result.content)
        if isinstance(parsed, list):
            return [str(s) for s in parsed[:5]]
        return []

    async def lint_page(
        self,
        tenant_id: int,
        slug: str,
        title: str,
        content: str,
        category: str = "",
        version: int = 1,
    ) -> Dict[str, Any]:
        """Lint a wiki page and return quality score + issues.

        Returns dict with 'quality_score', 'issues', and 'suggested_links'.
        """
        messages = [
            {"role": "system", "content": LINT_SYSTEM},
            {"role": "user", "content": LINT_USER.format(
                slug=slug,
                title=title,
                category=category or "unknown",
                version=version,
                content=content[:MAX_CONTENT_FOR_LINT],
            )},
        ]

        result: ChatCompletionResult = await self._gateway.chat_completion(
            tenant_id=tenant_id,
            messages=messages,
            task_type=TaskType.CHAT,
            temperature=0.2,
            max_tokens=1024,
        )

        parsed = _safe_parse_json(result.content)
        if parsed and isinstance(parsed, dict):
            return {
                "quality_score": parsed.get("quality_score", 50),
                "issues": parsed.get("issues", []),
                "suggested_links": parsed.get("suggested_links", []),
            }

        logger.warning("WikiLLMProcessor.lint_page: failed to parse lint result")
        return {"quality_score": 50, "issues": [], "suggested_links": []}


# Singleton accessor
_processor: Optional[WikiLLMProcessor] = None


def get_wiki_llm_processor() -> WikiLLMProcessor:
    global _processor
    if _processor is None:
        _processor = WikiLLMProcessor()
    return _processor
