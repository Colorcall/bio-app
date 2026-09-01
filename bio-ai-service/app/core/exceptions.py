"""
异常处理模块

统一异常处理，返回CommonResult格式
"""

from fastapi import FastAPI, Request, HTTPException
from fastapi.responses import JSONResponse
from fastapi.exceptions import RequestValidationError
from pydantic import ValidationError

from datetime import datetime, timezone

from .response import CommonResult, ErrorCode, get_error_message
from .logging import TraceContext


class BizException(Exception):
    """
    业务异常
    
    用于业务逻辑中抛出的可预期异常
    """
    def __init__(self, code: int, msg: str = None):
        self.code = code
        self.msg = msg or get_error_message(code)
        super().__init__(self.msg)


def register_exception_handlers(app: FastAPI):
    """注册全局异常处理器"""
    
    def _error_context(request: Request) -> dict:
        """Build common error context fields (Phase 3 — Task 3.3)."""
        return {
            "traceId": TraceContext.get_trace_id(),
            "timestamp": datetime.now(timezone.utc).isoformat(),
            "path": str(request.url.path),
        }

    @app.exception_handler(BizException)
    async def biz_exception_handler(request: Request, exc: BizException):
        """业务异常处理"""
        body = CommonResult.error(code=exc.code, msg=exc.msg).model_dump()
        body.update(_error_context(request))
        return JSONResponse(status_code=200, content=body)
    
    @app.exception_handler(HTTPException)
    async def http_exception_handler(request: Request, exc: HTTPException):
        """HTTP异常处理"""
        if isinstance(exc.detail, dict):
            code = exc.detail.get("code", exc.status_code)
            msg = exc.detail.get("msg", str(exc.detail))
        else:
            code = exc.status_code
            msg = str(exc.detail)
        
        body = CommonResult.error(code=code, msg=msg).model_dump()
        body.update(_error_context(request))
        return JSONResponse(
            status_code=exc.status_code if exc.status_code in [401, 403] else 200,
            content=body
        )
    
    @app.exception_handler(RequestValidationError)
    async def validation_exception_handler(request: Request, exc: RequestValidationError):
        """请求参数验证异常处理"""
        errors = exc.errors()
        error_msgs = []
        for error in errors:
            loc = ".".join(str(l) for l in error["loc"])
            error_msgs.append(f"{loc}: {error['msg']}")
        
        body = CommonResult.error(
            code=ErrorCode.BAD_REQUEST,
            msg=f"参数验证失败: {'; '.join(error_msgs)}"
        ).model_dump()
        body.update(_error_context(request))
        return JSONResponse(status_code=200, content=body)
    
    @app.exception_handler(ValidationError)
    async def pydantic_validation_handler(request: Request, exc: ValidationError):
        """Pydantic验证异常处理"""
        body = CommonResult.error(
            code=ErrorCode.BAD_REQUEST,
            msg=f"数据验证失败: {str(exc)}"
        ).model_dump()
        body.update(_error_context(request))
        return JSONResponse(status_code=200, content=body)
    
    @app.exception_handler(Exception)
    async def global_exception_handler(request: Request, exc: Exception):
        """全局异常处理"""
        import traceback
        import logging
        
        logger = logging.getLogger(__name__)
        logger.error(f"Unhandled exception: {exc}\n{traceback.format_exc()}")
        
        body = CommonResult.error(
            code=ErrorCode.INTERNAL_ERROR,
            msg=f"服务器内部错误: {str(exc)}"
        ).model_dump()
        body.update(_error_context(request))
        return JSONResponse(status_code=200, content=body)
