from datetime import datetime
from typing import Any, Dict, List, Optional

from fastapi import APIRouter, Depends, Query
from pydantic import BaseModel, Field

from app.core.auth import get_current_user, UserInfo
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger

logger = get_logger(__name__)
router = APIRouter()


def _parse_dt(value: Optional[str]) -> Optional[datetime]:
    if value is None:
        return None
    s = str(value).strip()
    if not s:
        return None
    if s.endswith("Z"):
        s = s[:-1] + "+00:00"
    try:
        return datetime.fromisoformat(s)
    except Exception:
        return None


class AuditLogItem(BaseModel):
    id: str
    tenant_id: int = Field(alias="tenantId")
    user_id: int = Field(alias="userId")
    action: str
    status: str
    resource: Optional[str] = None
    request_summary: Optional[str] = Field(None, alias="requestSummary")
    response_time_ms: int = Field(alias="responseTimeMs")
    row_count: Optional[int] = Field(None, alias="rowCount")
    error_message: Optional[str] = Field(None, alias="errorMessage")
    metadata: Optional[Dict[str, Any]] = None
    created_at: str = Field(alias="createdAt")

    class Config:
        populate_by_name = True


class AuditLogListResponse(BaseModel):
    items: List[AuditLogItem]
    total: int
    source: str


@router.get("/audit/logs", response_model=CommonResult[AuditLogListResponse])
async def list_audit_logs(
    action: Optional[str] = None,
    status: Optional[str] = None,
    resource: Optional[str] = None,
    user_id: Optional[int] = Query(None, alias="userId"),
    from_time: Optional[str] = Query(None, alias="fromTime"),
    to_time: Optional[str] = Query(None, alias="toTime"),
    limit: int = Query(50, ge=1, le=200),
    offset: int = Query(0, ge=0),
    user: UserInfo = Depends(get_current_user),
):
    tenant_id = int(user.tenant_id or 0)
    if tenant_id <= 0:
        return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg="tenant_id 无效")

    is_admin = int(user.user_type or 0) == 2
    effective_user_id = None
    if not is_admin:
        effective_user_id = int(user.user_id or 0)
    else:
        effective_user_id = user_id

    dt_from = _parse_dt(from_time)
    dt_to = _parse_dt(to_time)
    if from_time is not None and dt_from is None:
        return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg="fromTime 格式错误，需 ISO8601")
    if to_time is not None and dt_to is None:
        return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg="toTime 格式错误，需 ISO8601")

    try:
        from app.api.v1.db_service import db_list_audit_logs, db_count_audit_logs

        total = db_count_audit_logs(
            tenant_id=tenant_id,
            user_id=effective_user_id,
            action=action,
            status=status,
            resource=resource,
            from_time=dt_from,
            to_time=dt_to,
        )
        rows = db_list_audit_logs(
            tenant_id=tenant_id,
            user_id=effective_user_id,
            action=action,
            status=status,
            resource=resource,
            from_time=dt_from,
            to_time=dt_to,
            limit=limit,
            offset=offset,
        )

        items: List[AuditLogItem] = []
        for r in rows:
            created_at = r.get("created_at")
            created_at_str = created_at.isoformat() if hasattr(created_at, "isoformat") else str(created_at)
            items.append(
                AuditLogItem(
                    id=r.get("id"),
                    tenantId=r.get("tenant_id"),
                    userId=r.get("user_id"),
                    action=r.get("action"),
                    status=r.get("status"),
                    resource=r.get("resource"),
                    requestSummary=r.get("request_summary"),
                    responseTimeMs=int(r.get("response_time_ms") or 0),
                    rowCount=r.get("row_count"),
                    errorMessage=r.get("error_message"),
                    metadata=r.get("metadata"),
                    createdAt=created_at_str,
                )
            )

        return CommonResult.success(
            data=AuditLogListResponse(items=items, total=int(total), source="db")
        )

    except Exception as e:
        logger.warning(f"list_audit_logs db failed, fallback to memory: {e}")

    try:
        from app.core import audit as audit_core

        action_enum = None
        status_enum = None
        if action:
            try:
                action_enum = audit_core.AuditAction(action)
            except Exception:
                return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg="action 参数不合法")
        if status:
            try:
                status_enum = audit_core.AuditStatus(status)
            except Exception:
                return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg="status 参数不合法")

        total_items = audit_core.query_audit_logs(
            tenant_id=tenant_id,
            user_id=effective_user_id,
            action=action_enum,
            status=status_enum,
            from_time=dt_from,
            to_time=dt_to,
            limit=10000,
            offset=0,
        )
        page_items = audit_core.query_audit_logs(
            tenant_id=tenant_id,
            user_id=effective_user_id,
            action=action_enum,
            status=status_enum,
            from_time=dt_from,
            to_time=dt_to,
            limit=limit,
            offset=offset,
        )

        items: List[AuditLogItem] = []
        for r in page_items:
            items.append(
                AuditLogItem(
                    id=str(r.get("id")),
                    tenantId=int(r.get("tenant_id") or 0),
                    userId=int(r.get("user_id") or 0),
                    action=str(r.get("action")),
                    status=str(r.get("status")),
                    resource=r.get("resource"),
                    requestSummary=r.get("request_summary"),
                    responseTimeMs=int(r.get("response_time_ms") or 0),
                    rowCount=r.get("row_count"),
                    errorMessage=r.get("error_message"),
                    metadata=r.get("metadata"),
                    createdAt=str(r.get("timestamp")),
                )
            )

        return CommonResult.success(
            data=AuditLogListResponse(items=items, total=len(total_items), source="memory")
        )

    except Exception as e:
        logger.error(f"list_audit_logs fallback failed: {e}")
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg="审计日志查询失败")
