"""
文档加载器

支持多种文档格式的加载和文本提取
"""

import os
import mimetypes
from pathlib import Path
from typing import Optional, List, Dict, Any
from dataclasses import dataclass

from app.core.logging import get_logger
from app.core.config import settings


logger = get_logger(__name__)


# 支持的文件类型映射
SUPPORTED_EXTENSIONS = {
    ".pdf": "application/pdf",
    ".docx": "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    ".doc": "application/msword",
    ".xlsx": "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    ".xls": "application/vnd.ms-excel",
    ".txt": "text/plain",
    ".md": "text/markdown",
    ".csv": "text/csv",
}

# 最大文件大小（MB）
MAX_FILE_SIZE_MB = 100


@dataclass
class LoadedDocument:
    """加载的文档"""
    content: str
    metadata: Dict[str, Any]
    page_count: int = 1


class DocumentLoader:
    """
    文档加载器
    
    使用简化的方式加载文档，避免重型依赖
    后续可扩展使用Unstructured等库
    """
    
    def __init__(self):
        self.supported_extensions = list(SUPPORTED_EXTENSIONS.keys())
    
    def validate_file(self, file_path: str) -> tuple[bool, str]:
        """
        验证文件
        
        Returns:
            (is_valid, error_message)
        """
        path = Path(file_path)
        
        # 检查文件存在
        if not path.exists():
            return False, "文件不存在"
        
        # 检查扩展名
        ext = path.suffix.lower()
        if ext not in SUPPORTED_EXTENSIONS:
            return False, f"不支持的文件类型: {ext}"
        
        # 检查文件大小
        file_size_mb = path.stat().st_size / (1024 * 1024)
        if file_size_mb > MAX_FILE_SIZE_MB:
            return False, f"文件过大: {file_size_mb:.1f}MB (最大 {MAX_FILE_SIZE_MB}MB)"
        
        return True, ""
    
    def load(self, file_path: str) -> LoadedDocument:
        """
        加载文档
        
        Args:
            file_path: 文件路径
            
        Returns:
            LoadedDocument
        """
        path = Path(file_path)
        ext = path.suffix.lower()
        
        logger.info(f"Loading document: {path.name}")
        
        metadata = {
            "source": str(path),
            "filename": path.name,
            "file_type": ext[1:],  # 去掉点
            "file_size": path.stat().st_size,
        }
        
        # 根据文件类型选择加载方法
        if ext in [".txt", ".md", ".csv"]:
            content, page_count = self._load_text(path)
        elif ext == ".pdf":
            content, page_count = self._load_pdf(path)
        elif ext in [".docx", ".doc"]:
            content, page_count = self._load_word(path)
        elif ext in [".xlsx", ".xls"]:
            content, page_count = self._load_excel(path)
        else:
            raise ValueError(f"Unsupported file type: {ext}")
        
        metadata["page_count"] = page_count
        
        logger.info(f"Loaded document: {len(content)} chars, {page_count} pages")
        
        return LoadedDocument(
            content=content,
            metadata=metadata,
            page_count=page_count
        )
    
    def _load_text(self, path: Path) -> tuple[str, int]:
        """加载文本文件"""
        encodings = ["utf-8", "gbk", "gb2312", "latin-1"]
        
        for encoding in encodings:
            try:
                with open(path, "r", encoding=encoding) as f:
                    content = f.read()
                return content, 1
            except UnicodeDecodeError:
                continue
        
        # 最后尝试二进制读取
        with open(path, "rb") as f:
            content = f.read().decode("utf-8", errors="ignore")
        return content, 1
    
    def _load_pdf(self, path: Path) -> tuple[str, int]:
        """
        加载PDF文件
        
        使用pypdf或回退到简单方法
        """
        try:
            import pypdf
            
            reader = pypdf.PdfReader(str(path))
            pages = []
            for page in reader.pages:
                text = page.extract_text()
                if text:
                    pages.append(text)
            
            return "\f\n".join(pages), len(reader.pages)
        except ImportError:
            logger.warning("pypdf not installed, using fallback method")
            return self._fallback_load(path, "PDF")
        except Exception as e:
            logger.error(f"Failed to load PDF: {e}")
            return self._fallback_load(path, "PDF")
    
    def _load_word(self, path: Path) -> tuple[str, int]:
        """
        加载Word文件
        
        使用python-docx或回退到简单方法
        """
        try:
            from docx import Document
            
            doc = Document(str(path))
            paragraphs = [p.text for p in doc.paragraphs if p.text.strip()]
            
            return "\n\n".join(paragraphs), 1
        except ImportError:
            logger.warning("python-docx not installed, using fallback method")
            return self._fallback_load(path, "Word")
        except Exception as e:
            logger.error(f"Failed to load Word: {e}")
            return self._fallback_load(path, "Word")
    
    def _load_excel(self, path: Path) -> tuple[str, int]:
        """
        加载Excel文件
        
        使用openpyxl或回退到简单方法
        """
        try:
            import openpyxl
            
            wb = openpyxl.load_workbook(str(path), read_only=True, data_only=True)
            sheets_content = []
            
            for sheet_name in wb.sheetnames:
                sheet = wb[sheet_name]
                rows = []
                for row in sheet.iter_rows(values_only=True):
                    row_text = "\t".join(str(cell) if cell else "" for cell in row)
                    if row_text.strip():
                        rows.append(row_text)
                if rows:
                    sheets_content.append(f"=== {sheet_name} ===\n" + "\n".join(rows))
            
            wb.close()
            return "\n\n".join(sheets_content), len(wb.sheetnames)
        except ImportError:
            logger.warning("openpyxl not installed, using fallback method")
            return self._fallback_load(path, "Excel")
        except Exception as e:
            logger.error(f"Failed to load Excel: {e}")
            return self._fallback_load(path, "Excel")
    
    def _fallback_load(self, path: Path, file_type: str) -> tuple[str, int]:
        """
        回退加载方法
        
        当专用解析器不可用时使用
        """
        return f"[{file_type} 文件: {path.name}]\n\n该文件类型需要安装额外依赖才能解析内容。", 1


# 全局加载器实例
_loader: Optional[DocumentLoader] = None


def get_document_loader() -> DocumentLoader:
    """获取文档加载器"""
    global _loader
    if _loader is None:
        _loader = DocumentLoader()
    return _loader
