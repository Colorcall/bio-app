"""
Conversation Memory Management.

Phase 4 Task 4.3 — Intelligent conversation memory for long sessions.

Strategy:
  - Keep the most recent N messages as-is (sliding window).
  - When total messages exceed the window, generate an LLM summary
    of the older messages and prepend it as a system-level context.
  - Token-budget-aware: dynamically adjust the window size based on
    a configurable token budget.

Usage:
    from app.services.conversation_memory import ConversationMemory

    memory = ConversationMemory(max_tokens=3000, window_size=6)
    messages = memory.build_messages(history, system_prompt, user_query)

    # Or with async summarization:
    messages = await memory.build_messages_with_summary(
        history, system_prompt, user_query,
        conversation_id=conv_id, tenant_id=tid,
    )
"""

from __future__ import annotations

import json
from dataclasses import dataclass, field
from typing import Any, Dict, List, Optional

from app.core.logging import get_logger
from app.models.chat import ChatMessage

logger = get_logger(__name__)

# Rough token estimation: 1 token ≈ 1.5 chars for mixed CJK/English text
_CHARS_PER_TOKEN = 1.5


@dataclass
class MemoryConfig:
    """Configuration for conversation memory."""

    window_size: int = 6
    """Number of recent messages to keep verbatim (user + assistant pairs)."""

    max_history_tokens: int = 3000
    """Maximum token budget for history (summary + window combined)."""

    summary_max_tokens: int = 300
    """Maximum tokens for the generated summary."""

    auto_summarize: bool = True
    """Whether to auto-generate summaries when history exceeds the window."""

    summary_prompt: str = (
        "请用中文简洁地总结以下对话历史的要点，保留关键信息（如用户意图、"
        "已讨论的数据、结论等），不超过200字：\n\n{conversation}"
    )


def estimate_tokens(text: str) -> int:
    """Rough token count estimation for mixed CJK/English text."""
    if not text:
        return 0
    return max(1, int(len(text) / _CHARS_PER_TOKEN))


def estimate_messages_tokens(messages: List[Dict[str, str]]) -> int:
    """Estimate total tokens for a list of message dicts."""
    total = 0
    for m in messages:
        total += estimate_tokens(m.get("content", ""))
        total += 4  # overhead per message (role, delimiters)
    return total


class ConversationMemory:
    """
    Manages conversation history with sliding window and summarization.

    The memory ensures the total history fits within a token budget by:
    1. Keeping the most recent ``window_size`` messages verbatim.
    2. Summarizing older messages into a compact paragraph.
    3. Dynamically shrinking the window if even recent messages exceed budget.
    """

    def __init__(self, config: Optional[MemoryConfig] = None):
        self.config = config or MemoryConfig()

    # ── synchronous (no summary generation) ─────────────────────────

    def build_messages(
        self,
        history: List[ChatMessage],
        system_prompt: str,
        user_query: str,
        existing_summary: Optional[str] = None,
    ) -> List[Dict[str, str]]:
        """Build the message list with windowed history.

        If ``existing_summary`` is provided, it is prepended before the
        sliding window.  This method does NOT call the LLM to generate
        a new summary — use ``build_messages_with_summary`` for that.

        Returns:
            List of message dicts ready for the LLM API.
        """
        messages: List[Dict[str, str]] = []

        # 1. System prompt
        messages.append({"role": "system", "content": system_prompt})

        # 2. Calculate token budget remaining after system + user query
        budget = self.config.max_history_tokens
        budget -= estimate_tokens(system_prompt)
        budget -= estimate_tokens(user_query)
        budget -= 20  # overhead buffer

        if budget <= 0:
            # No room for history at all
            messages.append({"role": "user", "content": user_query})
            return messages

        # 3. Build the history portion
        history_msgs = self._select_history(history, existing_summary, budget)
        messages.extend(history_msgs)

        # 4. Current user query
        messages.append({"role": "user", "content": user_query})

        return messages

    # ── async (with LLM summarization) ──────────────────────────────

    async def build_messages_with_summary(
        self,
        history: List[ChatMessage],
        system_prompt: str,
        user_query: str,
        conversation_id: Optional[str] = None,
        tenant_id: Optional[int] = None,
        existing_summary: Optional[str] = None,
    ) -> List[Dict[str, str]]:
        """Build messages, generating a summary if history is long.

        If the history exceeds ``window_size`` and ``auto_summarize``
        is enabled, an LLM call summarizes the older messages.  The
        summary is stored back to the conversation record for reuse.
        """
        needs_summary = (
            self.config.auto_summarize
            and len(history) > self.config.window_size
            and not existing_summary
        )

        if needs_summary:
            older = history[: -self.config.window_size]
            existing_summary = await self._generate_summary(older)

            # Persist the summary for future calls
            if conversation_id and tenant_id and existing_summary:
                self._store_summary(conversation_id, tenant_id, existing_summary)

        return self.build_messages(
            history=history,
            system_prompt=system_prompt,
            user_query=user_query,
            existing_summary=existing_summary,
        )

    # ── internal helpers ────────────────────────────────────────────

    def _select_history(
        self,
        history: List[ChatMessage],
        summary: Optional[str],
        budget: int,
    ) -> List[Dict[str, str]]:
        """Select messages that fit within the token budget.

        Strategy:
          - If summary exists, prepend it as a system message.
          - Take messages from the end of history (most recent first)
            until budget is exhausted.
        """
        result: List[Dict[str, str]] = []

        # Reserve space for summary
        summary_tokens = 0
        if summary:
            summary_tokens = estimate_tokens(summary) + 4
            budget -= summary_tokens

        # Take from the end, up to window_size, fitting in budget
        window = list(history[-self.config.window_size:])

        # Shrink window if it doesn't fit
        while window and estimate_messages_tokens(
            [{"role": m.role.value, "content": m.content} for m in window]
        ) > budget:
            window.pop(0)  # drop the oldest in the window

        # Build result
        if summary:
            result.append({
                "role": "system",
                "content": f"[对话历史摘要] {summary}",
            })

        for msg in window:
            result.append({"role": msg.role.value, "content": msg.content})

        return result

    async def _generate_summary(
        self, messages: List[ChatMessage]
    ) -> Optional[str]:
        """Call LLM to summarize a list of messages."""
        if not messages:
            return None

        try:
            from app.rag.llm import get_llm_manager

            conversation_text = "\n".join(
                f"{m.role.value}: {m.content}" for m in messages
            )
            prompt = self.config.summary_prompt.format(
                conversation=conversation_text
            )

            llm = get_llm_manager()
            response = await llm.generate_with_fallback(
                messages=[
                    {"role": "system", "content": "你是一个对话摘要助手。"},
                    {"role": "user", "content": prompt},
                ],
                temperature=0.3,
                max_tokens=self.config.summary_max_tokens,
            )
            summary = (response.content or "").strip()
            logger.info(
                f"Generated conversation summary ({len(messages)} msgs → "
                f"{estimate_tokens(summary)} tokens)"
            )
            return summary if summary else None

        except Exception as e:
            logger.warning(f"Failed to generate summary: {e}")
            return None

    @staticmethod
    def _store_summary(
        conversation_id: str, tenant_id: int, summary: str
    ) -> None:
        """Persist the summary to the conversation record."""
        try:
            from app.api.v1.db_service import db_update_conversation

            db_update_conversation(
                conversation_id,
                tenant_id,
                {"summary": summary},
            )
        except Exception as e:
            logger.warning(f"Failed to store summary: {e}")

    # ── class-level convenience ─────────────────────────────────────

    @staticmethod
    def get_stored_summary(
        conversation_id: str, tenant_id: int
    ) -> Optional[str]:
        """Retrieve a previously stored summary from the DB."""
        try:
            from app.api.v1.db_service import db_get_conversation

            conv = db_get_conversation(conversation_id, tenant_id)
            if conv:
                return conv.get("summary")
        except Exception:
            pass
        return None


# ── singleton ───────────────────────────────────────────────────────

_memory: Optional[ConversationMemory] = None


def get_conversation_memory() -> ConversationMemory:
    """Return the global ConversationMemory instance."""
    global _memory
    if _memory is None:
        _memory = ConversationMemory()
    return _memory
