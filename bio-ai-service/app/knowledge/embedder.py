"""
向量嵌入器

将文本转换为向量表示
"""

import asyncio
import os
from typing import List, Optional
from abc import ABC, abstractmethod

from app.core.logging import get_logger
from app.core.config import settings


logger = get_logger(__name__)


class BaseEmbedder(ABC):
    """嵌入器基类"""
    
    @abstractmethod
    def embed_text(self, text: str) -> List[float]:
        """嵌入单个文本"""
        pass
    
    @abstractmethod
    def embed_texts(self, texts: List[str]) -> List[List[float]]:
        """批量嵌入文本"""
        pass
    
    @property
    @abstractmethod
    def dimension(self) -> int:
        """向量维度"""
        pass
    
    async def embed_text_async(self, text: str) -> List[float]:
        """Async wrapper: runs embed_text in a thread pool to avoid blocking the event loop."""
        return await asyncio.to_thread(self.embed_text, text)
    
    async def embed_texts_async(self, texts: List[str]) -> List[List[float]]:
        """Async wrapper: runs embed_texts in a thread pool to avoid blocking the event loop."""
        return await asyncio.to_thread(self.embed_texts, texts)


class SentenceTransformerEmbedder(BaseEmbedder):
    """
    SentenceTransformer嵌入器
    
    使用本地模型进行嵌入，推荐使用BGE-small-zh
    支持批量处理和进度回调
    """
    
    def __init__(self, model_name: str = None, batch_size: int = None):
        self.model_name = model_name or settings.embedding_model
        self.batch_size = batch_size or settings.embedding_batch_size
        self._model = None
        self._dimension = None
        
        logger.info(f"Initializing SentenceTransformer embedder: {self.model_name}, batch_size: {self.batch_size}")
    
    @property
    def model(self):
        """延迟加载模型"""
        if self._model is None:
            try:
                from sentence_transformers import SentenceTransformer
                
                # 设置HF镜像（如果配置了）
                if settings.hf_endpoint:
                    import os
                    os.environ["HF_ENDPOINT"] = settings.hf_endpoint
                
                self._model = SentenceTransformer(self.model_name)
                self._dimension = self._model.get_sentence_embedding_dimension()
                logger.info(f"Loaded model: {self.model_name}, dimension: {self._dimension}")
            except ImportError:
                logger.error("sentence-transformers not installed")
                raise ImportError("Please install sentence-transformers: pip install sentence-transformers")
            except Exception as e:
                logger.error(f"Failed to load model: {e}")
                raise
        return self._model
    
    @property
    def dimension(self) -> int:
        if self._dimension is None:
            _ = self.model  # 触发加载
        return self._dimension or 384  # BGE-small-zh默认维度
    
    def embed_text(self, text: str) -> List[float]:
        """嵌入单个文本"""
        embedding = self.model.encode(text, normalize_embeddings=True)
        return embedding.tolist()
    
    def embed_texts(self, texts: List[str], progress_callback=None) -> List[List[float]]:
        """
        批量嵌入文本
        
        Args:
            texts: 文本列表
            progress_callback: 进度回调函数 (processed_count, total_count) -> None
        """
        if not texts:
            return []
        
        total = len(texts)
        logger.info(f"Embedding {total} texts with batch_size={self.batch_size}")
        
        # 对于小批量，直接处理
        if total <= self.batch_size:
            embeddings = self.model.encode(
                texts,
                normalize_embeddings=True,
                show_progress_bar=False,
                batch_size=self.batch_size
            )
            if progress_callback:
                progress_callback(total, total)
            return embeddings.tolist()
        
        # 对于大批量，分批处理并报告进度
        all_embeddings = []
        processed = 0
        
        for i in range(0, total, self.batch_size):
            batch = texts[i:i + self.batch_size]
            batch_embeddings = self.model.encode(
                batch,
                normalize_embeddings=True,
                show_progress_bar=False,
                batch_size=self.batch_size
            )
            all_embeddings.extend(batch_embeddings.tolist())
            
            processed += len(batch)
            if progress_callback:
                progress_callback(processed, total)
            
            logger.debug(f"Embedded batch {i // self.batch_size + 1}, progress: {processed}/{total}")
        
        return all_embeddings
    
    def embed_texts_parallel(self, texts: List[str], max_workers: int = None) -> List[List[float]]:
        """
        并行批量嵌入（使用多线程）
        
        注意：SentenceTransformer内部已经优化，通常单线程batch就够快
        此方法主要用于CPU密集型后处理场景
        """
        import concurrent.futures
        
        if not texts:
            return []
        
        max_workers = max_workers or settings.embedding_max_workers
        total = len(texts)
        
        # 如果文本数量少，直接使用普通批处理
        if total <= self.batch_size * 2:
            return self.embed_texts(texts)
        
        # 分割成多个批次
        batches = [texts[i:i + self.batch_size] for i in range(0, total, self.batch_size)]
        
        # 并行处理（注意：PyTorch模型可能不是线程安全的，这里主要是示例）
        # 实际上SentenceTransformer的encode已经是优化过的
        all_embeddings = []
        for batch in batches:
            batch_embeddings = self.model.encode(
                batch,
                normalize_embeddings=True,
                show_progress_bar=False
            )
            all_embeddings.extend(batch_embeddings.tolist())
        
        return all_embeddings


class MockEmbedder(BaseEmbedder):
    """
    模拟嵌入器
    
    用于测试，不依赖外部模型
    """
    
    def __init__(self, dimension: int = 384):
        self._dimension = dimension
        logger.info(f"Using mock embedder with dimension: {dimension}")
    
    @property
    def dimension(self) -> int:
        return self._dimension
    
    def embed_text(self, text: str) -> List[float]:
        """生成模拟嵌入"""
        import hashlib
        
        # 使用文本哈希生成确定性的模拟向量
        hash_bytes = hashlib.sha256(text.encode()).digest()
        
        # 将哈希扩展为指定维度
        vector = []
        for i in range(self._dimension):
            byte_idx = i % len(hash_bytes)
            value = (hash_bytes[byte_idx] / 255.0) * 2 - 1  # 归一化到[-1, 1]
            vector.append(value)
        
        # 归一化
        norm = sum(v * v for v in vector) ** 0.5
        return [v / norm for v in vector]
    
    def embed_texts(self, texts: List[str]) -> List[List[float]]:
        """批量嵌入"""
        return [self.embed_text(text) for text in texts]


class OpenAIEmbedder(BaseEmbedder):
    """
    OpenAI兼容API嵌入器
    
    支持DeepSeek、Qwen等兼容OpenAI接口的服务
    """
    
    def __init__(
        self,
        api_key: str = None,
        api_base: str = None,
        model: str = "text-embedding-ada-002"
    ):
        self.api_key = api_key or settings.deepseek_api_key
        self.api_base = api_base or settings.deepseek_api_base
        self.model = model
        self._dimension = 1536  # OpenAI默认维度
        
        logger.info(f"Initializing OpenAI-compatible embedder: {self.model}")
    
    @property
    def dimension(self) -> int:
        return self._dimension
    
    def embed_text(self, text: str) -> List[float]:
        """嵌入单个文本"""
        return self.embed_texts([text])[0]
    
    def embed_texts(self, texts: List[str]) -> List[List[float]]:
        """批量嵌入文本"""
        try:
            import openai
            
            client = openai.OpenAI(
                api_key=self.api_key,
                base_url=self.api_base
            )
            
            response = client.embeddings.create(
                model=self.model,
                input=texts
            )
            
            embeddings = [item.embedding for item in response.data]
            return embeddings
            
        except ImportError:
            logger.error("openai not installed")
            raise ImportError("Please install openai: pip install openai")
        except Exception as e:
            logger.error(f"Embedding API error: {e}")
            raise


# ── EmbedderFactory — per-knowledge-base model selection (Phase 4 Task 4.2) ──

class EmbedderFactory:
    """
    Factory that creates / caches embedders by model name.

    Supports three kinds of model identifiers:
      - ``"mock"`` → MockEmbedder (for testing)
      - Starts with ``"openai:"`` or contains ``"/"`` with ``":"`` separator
        for remote API models, e.g. ``"openai:text-embedding-3-small"``
        or ``"remote:https://api.example.com:my-model"``
      - Everything else → SentenceTransformerEmbedder (local HF model)

    Usage::

        factory = get_embedder_factory()
        embedder = factory.get("BAAI/bge-small-zh-v1.5")   # local
        embedder = factory.get("openai:text-embedding-3-small")  # remote
        embedder = factory.get("mock")  # testing
    """

    def __init__(self):
        self._cache: dict[str, BaseEmbedder] = {}

    def get(self, model_name: Optional[str] = None) -> BaseEmbedder:
        """Return an embedder for the given model name (cached)."""
        model_name = (model_name or "").strip() or settings.embedding_model

        if model_name in self._cache:
            return self._cache[model_name]

        embedder = self._create(model_name)
        self._cache[model_name] = embedder
        return embedder

    def _create(self, model_name: str) -> BaseEmbedder:
        if model_name == "mock":
            return MockEmbedder()

        # Remote OpenAI-compatible API
        if model_name.startswith("openai:"):
            actual_model = model_name.split(":", 1)[1]
            return OpenAIEmbedder(model=actual_model)

        if model_name.startswith("remote:"):
            # Format: remote:<base_url>|<model>  (pipe separator to avoid URL colon conflicts)
            remainder = model_name[len("remote:"):]
            if "|" in remainder:
                base_url, model = remainder.rsplit("|", 1)
                return OpenAIEmbedder(api_base=base_url, model=model)
            return OpenAIEmbedder(model=remainder or "text-embedding-ada-002")

        # Local SentenceTransformer model
        try:
            embedder = SentenceTransformerEmbedder(model_name=model_name)
            _ = embedder.model  # verify loadable
            return embedder
        except ImportError:
            logger.warning(f"SentenceTransformer not available for {model_name}, using mock")
            return MockEmbedder()
        except Exception as e:
            logger.warning(f"Failed to load model {model_name} ({e}), using mock")
            return MockEmbedder()

    def list_cached(self) -> list[str]:
        """Return names of currently cached models."""
        return list(self._cache.keys())

    def clear(self) -> None:
        """Clear the cache (for testing)."""
        self._cache.clear()


# ── singletons ──────────────────────────────────────────────────────

_embedder: Optional[BaseEmbedder] = None
_factory: Optional[EmbedderFactory] = None


def get_embedder_factory() -> EmbedderFactory:
    """Return the global EmbedderFactory instance."""
    global _factory
    if _factory is None:
        _factory = EmbedderFactory()
    return _factory


def get_embedder(use_mock: bool = False) -> BaseEmbedder:
    """
    获取嵌入器
    
    Args:
        use_mock: 是否使用模拟嵌入器（用于测试）
    """
    global _embedder
    
    if _embedder is not None:
        return _embedder
    
    if use_mock:
        _embedder = MockEmbedder()
    else:
        # 尝试使用SentenceTransformer
        try:
            _embedder = SentenceTransformerEmbedder()
            # 尝试加载模型以验证可用性
            _ = _embedder.model
        except ImportError:
            logger.warning("SentenceTransformer not available, using mock embedder")
            _embedder = MockEmbedder()
        except Exception as e:
            logger.warning(f"Failed to load embedding model ({e}), using mock embedder for testing")
            _embedder = MockEmbedder()
    
    return _embedder


def reset_embedder():
    """重置嵌入器（用于测试）"""
    global _embedder
    _embedder = None
