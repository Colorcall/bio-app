"""
RAG对话链

整合检索和生成
"""

import json
from typing import AsyncGenerator, Optional, List, Dict, Any

from app.core.logging import get_logger
from app.core.tenant import TenantContext
from app.core.metrics import QDRANT_FALLBACK_TOTAL
from app.models.chat import ChatMessage, MessageRole, StreamChunk
from .retriever import get_retriever, RetrievedContext
from .llm import get_llm_manager, LLMResponse
from app.services.conversation_memory import get_conversation_memory


logger = get_logger(__name__)


# 系统提示词模板
SYSTEM_PROMPT_WITH_CONTEXT = """你是生物多样性领域的AI助手，擅长回答关于物种、生态系统、保护等方面的问题。

请基于以下参考资料回答用户问题。如果参考资料中没有相关信息，请据实告知用户。

## 参考资料

{context}

## 回答要求

1. 优先使用参考资料中的信息回答
2. 如果参考资料不足以回答，可以基于你的知识补充，但需注明
3. 回答要准确、专业、易懂
4. 适当使用列表和结构化格式提高可读性
"""

SYSTEM_PROMPT_NO_CONTEXT = """你是生物多样性领域的AI助手，擅长回答关于物种、生态系统、保护等方面的问题。

请基于你的专业知识回答用户问题。回答要准确、专业、易懂。
"""


class RAGChain:
    """
    RAG对话链
    
    将检索和生成整合在一起
    """
    
    def __init__(self):
        self.retriever = get_retriever()
        self.llm_manager = get_llm_manager()
    
    async def invoke(
        self,
        query: str,
        knowledge_base_id: Optional[str] = None,
        knowledge_base_ids: Optional[List[str]] = None,
        history: Optional[List[ChatMessage]] = None,
        use_rag: bool = True,
        use_wiki: bool = True,
        top_k: int = 5,
        temperature: float = 0.7,
        max_tokens: int = 2048,
        tenant_id: int = None
    ) -> tuple[LLMResponse, List[Dict[str, Any]]]:
        """
        执行RAG对话（非流式）
        
        Args:
            query: 用户问题
            knowledge_base_id: 知识库ID
            history: 对话历史
            use_rag: 是否使用RAG
            top_k: 检索数量
            temperature: 生成温度
            max_tokens: 最大token数
            tenant_id: 租户ID
            
        Returns:
            (LLM响应, 来源列表)
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        # 构建消息
        messages, sources = self._build_messages(
            query=query,
            knowledge_base_id=knowledge_base_id,
            knowledge_base_ids=knowledge_base_ids,
            history=history,
            use_rag=use_rag,
            use_wiki=use_wiki,
            top_k=top_k,
            tenant_id=tenant_id
        )
        
        # 调用LLM
        response = await self.llm_manager.generate_with_fallback(
            messages=messages,
            temperature=temperature,
            max_tokens=max_tokens
        )
        
        return response, sources
    
    async def stream(
        self,
        query: str,
        knowledge_base_id: Optional[str] = None,
        knowledge_base_ids: Optional[List[str]] = None,
        history: Optional[List[ChatMessage]] = None,
        use_rag: bool = True,
        use_wiki: bool = True,
        top_k: int = 5,
        temperature: float = 0.7,
        max_tokens: int = 2048,
        tenant_id: int = None
    ) -> AsyncGenerator[StreamChunk, None]:
        """
        执行RAG对话（流式）
        
        Yields:
            StreamChunk对象
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        # 构建消息
        messages, sources = self._build_messages(
            query=query,
            knowledge_base_id=knowledge_base_id,
            knowledge_base_ids=knowledge_base_ids,
            history=history,
            use_rag=use_rag,
            use_wiki=use_wiki,
            top_k=top_k,
            tenant_id=tenant_id
        )
        
        # 先返回来源信息
        for source in sources:
            yield StreamChunk(type="source", source=source)
        
        # 流式生成
        full_content = ""
        try:
            async for chunk in self.llm_manager.generate_stream_with_fallback(
                messages=messages,
                temperature=temperature,
                max_tokens=max_tokens
            ):
                full_content += chunk
                yield StreamChunk(type="delta", content=chunk)
            
            # 完成
            yield StreamChunk(
                type="done",
                metadata={
                    "total_chars": len(full_content),
                    "source_count": len(sources)
                }
            )
            
        except Exception as e:
            logger.error(f"RAG stream error: {e}")
            yield StreamChunk(type="error", content=str(e))
    
    def _build_messages(
        self,
        query: str,
        knowledge_base_id: Optional[str],
        knowledge_base_ids: Optional[List[str]],
        history: Optional[List[ChatMessage]],
        use_rag: bool,
        top_k: int,
        tenant_id: int,
        use_wiki: bool = True,
    ) -> tuple[List[Dict[str, str]], List[Dict[str, Any]]]:
        """
        构建消息列表
        
        Returns:
            (消息列表, 来源列表)
        """
        messages = []
        sources = []
        
        # 1. 构建系统提示词
        kb_ids: List[str] = []
        if knowledge_base_ids:
            kb_ids = [kb for kb in knowledge_base_ids if kb]
        elif knowledge_base_id:
            kb_ids = [knowledge_base_id]

        rag_available = True

        if use_rag and kb_ids:
            # 检索相关文档（支持多知识库，按 score 聚合后取 top_k）
            logger.info(f"RAG enabled: kb_ids={kb_ids}, tenant_id={tenant_id}, top_k={top_k}")
            contexts: List[RetrievedContext] = []
            retrieval_errors: List[str] = []
            for kb_id in kb_ids:
                try:
                    logger.info(f"Retrieving from knowledge base: {kb_id}")
                    retrieved = self.retriever.retrieve(
                        query=query,
                        knowledge_base_id=kb_id,
                        top_k=top_k,
                        tenant_id=tenant_id,
                    )
                    logger.info(f"Retrieved {len(retrieved)} contexts from kb={kb_id}")
                    contexts.extend(retrieved)
                except Exception as e:
                    retrieval_errors.append(str(e))
                    logger.warning(f"Retrieve failed for kb={kb_id}: {e}", exc_info=True)

            if not contexts:
                logger.info("No contexts with default threshold, retry with relaxed threshold (0.1)")
                for kb_id in kb_ids:
                    try:
                        relaxed = self.retriever.retrieve(
                            query=query,
                            knowledge_base_id=kb_id,
                            top_k=top_k,
                            score_threshold=0.1,
                            tenant_id=tenant_id,
                        )
                        logger.info(f"Relaxed retrieval from kb={kb_id} returned {len(relaxed)} contexts")
                        contexts.extend(relaxed)
                    except Exception as e:
                        retrieval_errors.append(str(e))
                        logger.warning(f"Relaxed retrieve failed for kb={kb_id}: {e}", exc_info=True)
            
            if not contexts:
                rag_available = False
                # Determine fallback reason
                reason = "no_results"
                for err in retrieval_errors:
                    if "unreachable" in err.lower() or "connection" in err.lower():
                        reason = "unreachable"
                        break
                    if "collection" in err.lower() or "not found" in err.lower():
                        reason = "collection_missing"
                        break
                QDRANT_FALLBACK_TOTAL.labels(reason=reason).inc()
                logger.warning(
                    f"RAG fallback to LLM-only (reason={reason}). "
                    f"Check: 1) Qdrant running? 2) Documents embedded? 3) Tenant ID={tenant_id} correct?"
                )

            if len(contexts) > top_k:
                contexts.sort(key=lambda c: c.score, reverse=True)
                contexts = contexts[:top_k]
            
            if contexts:
                context_text = self.retriever.format_context(contexts)
                # Phase 5: Inject wiki context alongside RAG context (gated by use_wiki)
                wiki_context = self._get_wiki_context(query, tenant_id) if use_wiki else ""
                if wiki_context:
                    context_text += wiki_context
                system_prompt = SYSTEM_PROMPT_WITH_CONTEXT.format(context=context_text)
                sources = self.retriever.get_sources(contexts)
                # Append wiki sources (gated by use_wiki)
                if use_wiki:
                    wiki_sources = self._get_wiki_sources(query, tenant_id)
                    sources.extend(wiki_sources)
            else:
                # No RAG context — try wiki-only context
                wiki_context = self._get_wiki_context(query, tenant_id) if use_wiki else ""
                if wiki_context:
                    system_prompt = SYSTEM_PROMPT_WITH_CONTEXT.format(context=wiki_context)
                    sources = self._get_wiki_sources(query, tenant_id)
                else:
                    system_prompt = SYSTEM_PROMPT_NO_CONTEXT
        elif use_wiki:
            # RAG disabled or no KB selected — still consult Wiki
            wiki_context = self._get_wiki_context(query, tenant_id)
            if wiki_context:
                system_prompt = SYSTEM_PROMPT_WITH_CONTEXT.format(context=wiki_context)
                sources = self._get_wiki_sources(query, tenant_id)
            else:
                system_prompt = SYSTEM_PROMPT_NO_CONTEXT
        else:
            system_prompt = SYSTEM_PROMPT_NO_CONTEXT
        
        messages.append({"role": "system", "content": system_prompt})
        
        # 2. 添加历史消息 (via ConversationMemory — sliding window + summary)
        if history:
            memory = get_conversation_memory()
            history_msgs = memory._select_history(
                history=history,
                summary=None,
                budget=memory.config.max_history_tokens,
            )
            messages.extend(history_msgs)
        
        # 3. 添加当前问题
        messages.append({"role": "user", "content": query})
        
        return messages, sources

    @staticmethod
    def _get_wiki_context(query: str, tenant_id: int) -> str:
        """Fetch wiki context for hybrid RAG (Phase 5)."""
        try:
            from app.wiki.hybrid import get_wiki_context_provider
            return get_wiki_context_provider().get_wiki_context(
                query, tenant_id, feature="chat"
            )
        except Exception:
            return ""

    @staticmethod
    def _get_wiki_sources(query: str, tenant_id: int) -> List[Dict[str, Any]]:
        """Fetch wiki source metadata for hybrid RAG (Phase 5)."""
        try:
            from app.wiki.hybrid import get_wiki_context_provider
            # Don't re-log here — already logged via get_wiki_context in the same flow.
            return get_wiki_context_provider().get_wiki_sources(query, tenant_id)
        except Exception:
            return []


# 全局RAG链实例
_rag_chain: Optional[RAGChain] = None


def get_rag_chain() -> RAGChain:
    """获取RAG链"""
    global _rag_chain
    if _rag_chain is None:
        _rag_chain = RAGChain()
    return _rag_chain
