"""
日志模块

JSON格式日志，包含trace_id、tenant_id、user_id等上下文信息
"""

import logging
import sys
import uuid
import json
from contextvars import ContextVar
from datetime import datetime
from typing import Optional

from pythonjsonlogger import jsonlogger


# 请求追踪ID上下文
_trace_id: ContextVar[Optional[str]] = ContextVar("trace_id", default=None)


class TraceContext:
    """追踪上下文管理"""
    
    @staticmethod
    def get_trace_id() -> str:
        """获取当前追踪ID，如果不存在则创建"""
        tid = _trace_id.get()
        if tid is None:
            tid = str(uuid.uuid4())[:8]
            _trace_id.set(tid)
        return tid
    
    @staticmethod
    def set_trace_id(trace_id: str):
        """设置追踪ID"""
        _trace_id.set(trace_id)
    
    @staticmethod
    def clear():
        """清除追踪ID"""
        _trace_id.set(None)


class ContextualJsonFormatter(jsonlogger.JsonFormatter):
    """
    自定义JSON日志格式化器
    
    自动注入 trace_id、tenant_id、user_id 等上下文信息
    """
    
    def add_fields(self, log_record, record, message_dict):
        super().add_fields(log_record, record, message_dict)
        
        # 时间戳
        log_record["timestamp"] = datetime.utcnow().isoformat() + "Z"
        log_record["level"] = record.levelname
        log_record["logger"] = record.name
        
        # 追踪ID
        log_record["trace_id"] = _trace_id.get() or "-"
        
        # 从tenant模块获取租户和用户信息
        try:
            from .tenant import TenantContext
            log_record["tenant_id"] = TenantContext.get_tenant_id_or_default(0)
            log_record["user_id"] = TenantContext.get_user_id() or 0
        except Exception:
            log_record["tenant_id"] = 0
            log_record["user_id"] = 0
        
        # 来源信息
        log_record["module"] = record.module
        log_record["function"] = record.funcName
        log_record["line"] = record.lineno
        
        # 异常信息
        if record.exc_info:
            log_record["exception"] = self.formatException(record.exc_info)


def setup_logging(log_level: str = "INFO", json_format: bool = True):
    """
    配置日志系统
    
    Args:
        log_level: 日志级别
        json_format: 是否使用JSON格式
    """
    root_logger = logging.getLogger()
    root_logger.setLevel(getattr(logging, log_level.upper()))
    
    # 移除现有处理器
    for handler in root_logger.handlers[:]:
        root_logger.removeHandler(handler)
    
    # 创建控制台处理器
    console_handler = logging.StreamHandler(sys.stdout)
    console_handler.setLevel(getattr(logging, log_level.upper()))
    
    if json_format:
        # JSON格式
        formatter = ContextualJsonFormatter(
            fmt="%(timestamp)s %(level)s %(name)s %(message)s"
        )
    else:
        # 传统格式（开发调试用）
        formatter = logging.Formatter(
            "%(asctime)s - %(name)s - %(levelname)s - [%(trace_id)s] - %(message)s",
            defaults={"trace_id": "-"}
        )
    
    console_handler.setFormatter(formatter)
    root_logger.addHandler(console_handler)
    
    # 降低第三方库日志级别
    logging.getLogger("uvicorn.access").setLevel(logging.WARNING)
    logging.getLogger("httpx").setLevel(logging.WARNING)
    logging.getLogger("httpcore").setLevel(logging.WARNING)
    
    return root_logger


def get_logger(name: str) -> logging.Logger:
    """获取日志器"""
    return logging.getLogger(name)
