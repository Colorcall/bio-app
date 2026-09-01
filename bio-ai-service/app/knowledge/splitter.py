"""
文本分割器

将长文本分割成适合向量化的短块
支持中文文档优化、页面感知分割
"""

import re
from typing import List, Optional, Dict, Any
from dataclasses import dataclass

from app.core.logging import get_logger
from app.core.config import settings


logger = get_logger(__name__)


@dataclass
class TextChunk:
    """文本分块"""
    content: str
    chunk_index: int
    start_char: int
    end_char: int
    metadata: Dict[str, Any]


class TextSplitter:
    """
    文本分割器
    
    使用递归字符分割策略，优先在自然断点分割
    支持中文文档优化和页面感知分割
    """
    
    # 页面分隔符模式（用于PDF等多页文档）
    PAGE_SEPARATOR_PATTERN = re.compile(r'\n{2,}|\f|(?:^|\n)(?:第\s*\d+\s*页|Page\s*\d+)(?:\n|$)', re.IGNORECASE)
    
    def __init__(
        self,
        chunk_size: int = None,
        chunk_overlap: int = None,
        min_chunk_size: int = None,
        separators: Optional[List[str]] = None,
        page_aware: bool = True
    ):
        """
        初始化分割器
        
        Args:
            chunk_size: 每个块的目标大小（字符数），默认从配置读取
            chunk_overlap: 块之间的重叠大小，默认从配置读取
            min_chunk_size: 最小块大小，小于此值会合并
            separators: 分隔符列表，按优先级排序
            page_aware: 是否启用页面感知分割
        """
        self.chunk_size = chunk_size or settings.chunk_size
        self.chunk_overlap = chunk_overlap or settings.chunk_overlap
        self.min_chunk_size = min_chunk_size or settings.min_chunk_size
        self.page_aware = page_aware
        
        # 优化的中文分隔符列表
        self.separators = separators or [
            "\n\n\n",  # 多段落分隔
            "\n\n",    # 段落
            "\n",      # 换行
            "。\n",    # 中文句号+换行（常见于PDF）
            "。",      # 中文句号
            "！",      # 中文感叹号
            "？",      # 中文问号
            "；",      # 中文分号
            "：",      # 中文冒号（常用于标题后）
            ".\n",     # 英文句号+换行
            ".",       # 英文句号
            "!",       # 英文感叹号
            "?",       # 英文问号
            ";",       # 英文分号
            ":",       # 英文冒号
            "，",      # 中文逗号
            ",",       # 英文逗号
            " ",       # 空格
            "",        # 字符级分割（最后手段）
        ]
    
    def split(self, text: str, metadata: Optional[Dict[str, Any]] = None) -> List[TextChunk]:
        """
        分割文本
        
        Args:
            text: 要分割的文本
            metadata: 附加到每个块的元数据
            
        Returns:
            TextChunk列表
        """
        if not text or not text.strip():
            return []
        
        metadata = metadata or {}
        
        # 清理文本（保留结构）
        text = self._clean_text(text)
        
        # 页面感知分割：先按页面分割，再对每页分块
        if self.page_aware:
            chunks_content = self._split_by_pages(text)
        else:
            chunks_content = self._split_text(text, self.separators)
        
        # 合并过小的块
        chunks_content = self._merge_small_chunks(chunks_content)
        
        # 创建TextChunk对象
        chunks = []
        char_offset = 0
        
        for i, content in enumerate(chunks_content):
            content_stripped = content.strip()
            if not content_stripped:
                continue
                
            chunk = TextChunk(
                content=content_stripped,
                chunk_index=i,
                start_char=char_offset,
                end_char=char_offset + len(content),
                metadata={
                    **metadata,
                    "chunk_index": i,
                    "chunk_size": len(content_stripped),
                    "start_char": char_offset,
                    "end_char": char_offset + len(content)
                }
            )
            chunks.append(chunk)
            
            # 考虑重叠
            char_offset += len(content) - self.chunk_overlap
        
        # 重新编号chunk_index
        for i, chunk in enumerate(chunks):
            chunk.chunk_index = i
            chunk.metadata["chunk_index"] = i
        
        avg_size = sum(len(c.content) for c in chunks) // max(len(chunks), 1)
        logger.info(f"Split text ({len(text)} chars) into {len(chunks)} chunks (avg {avg_size} chars, target {self.chunk_size})")
        
        return chunks
    
    def _split_by_pages(self, text: str) -> List[str]:
        """
        按页面分割文本，然后对每页进行分块
        
        适用于PDF等多页文档
        """
        # 尝试按页面分隔符分割
        pages = self.PAGE_SEPARATOR_PATTERN.split(text)
        pages = [p.strip() for p in pages if p and p.strip()]
        
        if len(pages) <= 1:
            # 没有找到页面分隔符，使用普通分割
            return self._split_text(text, self.separators)
        
        # 对每页进行分块
        all_chunks = []
        for page_idx, page_content in enumerate(pages):
            if not page_content.strip():
                continue
            
            # 递归分割每页
            page_chunks = self._split_text(page_content, self.separators)
            all_chunks.extend(page_chunks)
        
        logger.debug(f"Page-aware split: {len(pages)} pages -> {len(all_chunks)} chunks")
        return all_chunks
    
    def _clean_text(self, text: str) -> str:
        """
        清理文本，保留结构
        
        对于中文文档，避免过度清理导致结构丢失
        """
        # 移除控制字符（保留换行符和制表符）
        text = re.sub(r'[\x00-\x08\x0b\x0c\x0e-\x1f\x7f]', '', text)
        
        # 将多个连续空格替换为单个空格（但保留换行）
        text = re.sub(r'[^\S\n]+', ' ', text)
        
        # 将3个以上连续换行替换为2个换行（段落分隔）
        text = re.sub(r'\n{3,}', '\n\n', text)
        
        # 移除行首尾空格
        lines = [line.strip() for line in text.split('\n')]
        text = '\n'.join(lines)
        
        return text.strip()
    
    def _split_text(self, text: str, separators: List[str]) -> List[str]:
        """
        递归分割文本
        
        尝试使用第一个分隔符分割，如果块仍然太大，
        则使用下一个分隔符继续分割
        """
        if not text:
            return []
        
        # 如果文本已经足够小，直接返回
        if len(text) <= self.chunk_size:
            return [text]
        
        # 没有更多分隔符，强制按字符分割
        if not separators:
            return self._split_by_size(text)
        
        separator = separators[0]
        remaining_separators = separators[1:]
        
        # 使用当前分隔符分割
        if separator:
            splits = text.split(separator)
        else:
            # 空分隔符 = 字符级分割
            splits = list(text)
        
        # 处理分割结果
        chunks = []
        current_chunk = ""
        
        for split in splits:
            # 添加分隔符回来（除了空分隔符）
            piece = split + (separator if separator else "")
            
            if len(current_chunk) + len(piece) <= self.chunk_size:
                current_chunk += piece
            else:
                # 当前块已满
                if current_chunk:
                    chunks.append(current_chunk)
                
                # 如果单个片段就超过大小，需要进一步分割
                if len(piece) > self.chunk_size:
                    sub_chunks = self._split_text(piece, remaining_separators)
                    chunks.extend(sub_chunks)
                    current_chunk = ""
                else:
                    current_chunk = piece
        
        # 添加最后一个块
        if current_chunk:
            chunks.append(current_chunk)
        
        return chunks
    
    def _split_by_size(self, text: str) -> List[str]:
        """按固定大小分割"""
        chunks = []
        for i in range(0, len(text), self.chunk_size - self.chunk_overlap):
            chunk = text[i:i + self.chunk_size]
            if chunk:
                chunks.append(chunk)
        return chunks
    
    def _merge_small_chunks(self, chunks: List[str], min_size: int = None) -> List[str]:
        """合并过小的块"""
        if not chunks:
            return []
        
        min_size = min_size or self.min_chunk_size
        merged = []
        current = ""
        
        for chunk in chunks:
            chunk_stripped = chunk.strip()
            if not chunk_stripped:
                continue
                
            if len(current) + len(chunk_stripped) + 1 <= self.chunk_size:
                if current:
                    current += "\n" + chunk_stripped
                else:
                    current = chunk_stripped
            else:
                if current:
                    merged.append(current)
                current = chunk_stripped
        
        if current:
            merged.append(current)
        
        # 如果最后一个块太小，合并到前一个
        if len(merged) > 1 and len(merged[-1]) < min_size:
            merged[-2] += "\n" + merged[-1]
            merged.pop()
        
        return merged
    
    def split_with_overlap(self, text: str, metadata: Optional[Dict[str, Any]] = None) -> List[TextChunk]:
        """
        带重叠的分割（用于需要更好上下文连续性的场景）
        
        每个chunk会包含前一个chunk的最后overlap部分
        """
        chunks = self.split(text, metadata)
        
        if len(chunks) <= 1 or self.chunk_overlap <= 0:
            return chunks
        
        # 添加重叠内容
        overlapped_chunks = [chunks[0]]
        
        for i in range(1, len(chunks)):
            prev_content = chunks[i - 1].content
            curr_content = chunks[i].content
            
            # 从前一个chunk获取overlap部分
            overlap_text = prev_content[-self.chunk_overlap:] if len(prev_content) > self.chunk_overlap else prev_content
            
            # 创建新的chunk，包含overlap
            new_content = f"...{overlap_text}\n{curr_content}"
            
            overlapped_chunk = TextChunk(
                content=new_content,
                chunk_index=i,
                start_char=chunks[i].start_char,
                end_char=chunks[i].end_char,
                metadata={
                    **chunks[i].metadata,
                    "has_overlap": True,
                    "overlap_chars": len(overlap_text)
                }
            )
            overlapped_chunks.append(overlapped_chunk)
        
        return overlapped_chunks


# 全局分割器实例
_splitter: Optional[TextSplitter] = None
_splitters_by_file_type: Dict[str, TextSplitter] = {}


def get_text_splitter(
    chunk_size: int = None,
    chunk_overlap: int = None,
    force_new: bool = False
) -> TextSplitter:
    """
    获取文本分割器
    
    Args:
        chunk_size: 块大小，默认从配置读取
        chunk_overlap: 重叠大小，默认从配置读取
        force_new: 是否强制创建新实例
    """
    global _splitter
    
    chunk_size = chunk_size or settings.chunk_size
    chunk_overlap = chunk_overlap or settings.chunk_overlap
    
    if force_new or _splitter is None or _splitter.chunk_size != chunk_size:
        _splitter = TextSplitter(chunk_size=chunk_size, chunk_overlap=chunk_overlap)
    return _splitter


def get_document_text_splitter(
    file_type: str,
    chunk_size: int = None,
    chunk_overlap: int = None,
    force_new: bool = False,
) -> TextSplitter:
    global _splitters_by_file_type

    file_type = (file_type or "").lower()
    chunk_size = chunk_size or settings.chunk_size
    chunk_overlap = chunk_overlap or settings.chunk_overlap

    key = f"{file_type}:{chunk_size}:{chunk_overlap}"
    if not force_new and key in _splitters_by_file_type:
        return _splitters_by_file_type[key]

    if file_type == "pdf":
        splitter = TextSplitter(chunk_size=chunk_size, chunk_overlap=chunk_overlap, page_aware=True)
    elif file_type in {"xlsx", "xls", "csv"}:
        splitter = TextSplitter(
            chunk_size=chunk_size,
            chunk_overlap=chunk_overlap,
            page_aware=False,
            separators=["\n\n", "\n", "\t", "，", ",", " ", ""],
        )
    elif file_type in {"docx", "doc"}:
        splitter = TextSplitter(
            chunk_size=chunk_size,
            chunk_overlap=chunk_overlap,
            page_aware=False,
            separators=["\n\n\n", "\n\n", "\n", "。", "！", "？", ".", "!", "?", ";", ":", " ", ""],
        )
    else:
        splitter = TextSplitter(chunk_size=chunk_size, chunk_overlap=chunk_overlap)

    _splitters_by_file_type[key] = splitter
    return splitter


def reset_splitter():
    """重置分割器（用于测试或配置更新后）"""
    global _splitter, _splitters_by_file_type
    _splitter = None
    _splitters_by_file_type = {}
