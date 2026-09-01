"""
Token用量统计与预算管理API

提供Token用量查询和预算配置功能
"""

from typing import List, Optional
from datetime import datetime, date
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.core.auth import get_current_user, UserInfo
from app.core.response import CommonResult
from app.core.logging import get_logger
from app.api.v1.db_service import get_connection
from sqlalchemy import text

logger = get_logger(__name__)

router = APIRouter(tags=["用量统计"])


# ========== 数据模型 ==========

class UsageDetailVO(BaseModel):
    total_tokens: int = 0
    prompt_tokens: int = 0
    completion_tokens: int = 0
    total_requests: int = 0


class BudgetStatusVO(BaseModel):
    allowed: bool = True
    daily_remaining: int = -1
    monthly_remaining: int = -1
    reason: Optional[str] = None


class TokenUsageSummaryVO(BaseModel):
    today: UsageDetailVO = Field(default_factory=UsageDetailVO)
    this_month: UsageDetailVO = Field(default_factory=UsageDetailVO)
    budget: BudgetStatusVO = Field(default_factory=BudgetStatusVO)


class TenantBudgetVO(BaseModel):
    tenant_id: int
    daily_token_limit: int = 0
    monthly_token_limit: int = 0
    enabled: bool = True
    remark: Optional[str] = None
    create_time: Optional[str] = None
    update_time: Optional[str] = None


class BudgetListVO(BaseModel):
    total: int = 0
    page: int = 1
    page_size: int = 20
    items: List[TenantBudgetVO] = Field(default_factory=list)


# ========== 辅助函数 ==========

def _get_today_usage(tenant_id: int) -> UsageDetailVO:
    """获取今日用量"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT 
                COALESCE(SUM(total_tokens), 0) as total_tokens,
                COALESCE(SUM(prompt_tokens), 0) as prompt_tokens,
                COALESCE(SUM(completion_tokens), 0) as completion_tokens,
                COUNT(*) as total_requests
            FROM bio_ai_token_usage
            WHERE tenant_id = :tenant_id AND DATE(create_time) = CURDATE()
        """), {"tenant_id": tenant_id})
        row = result.fetchone()
        if row:
            return UsageDetailVO(
                total_tokens=int(row.total_tokens),
                prompt_tokens=int(row.prompt_tokens),
                completion_tokens=int(row.completion_tokens),
                total_requests=int(row.total_requests)
            )
    return UsageDetailVO()


def _get_month_usage(tenant_id: int) -> UsageDetailVO:
    """获取本月用量"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT 
                COALESCE(SUM(total_tokens), 0) as total_tokens,
                COALESCE(SUM(prompt_tokens), 0) as prompt_tokens,
                COALESCE(SUM(completion_tokens), 0) as completion_tokens,
                COUNT(*) as total_requests
            FROM bio_ai_token_usage
            WHERE tenant_id = :tenant_id 
              AND YEAR(create_time) = YEAR(CURDATE()) 
              AND MONTH(create_time) = MONTH(CURDATE())
        """), {"tenant_id": tenant_id})
        row = result.fetchone()
        if row:
            return UsageDetailVO(
                total_tokens=int(row.total_tokens),
                prompt_tokens=int(row.prompt_tokens),
                completion_tokens=int(row.completion_tokens),
                total_requests=int(row.total_requests)
            )
    return UsageDetailVO()


def _get_budget(tenant_id: int) -> Optional[dict]:
    """获取租户预算配置"""
    with get_connection() as conn:
        result = conn.execute(text("""
            SELECT tenant_id, daily_token_limit, monthly_token_limit, enabled, remark, create_time, update_time
            FROM bio_ai_token_budget
            WHERE tenant_id = :tenant_id AND deleted = 0
        """), {"tenant_id": tenant_id})
        row = result.fetchone()
        if row:
            return {
                "tenant_id": row.tenant_id,
                "daily_token_limit": row.daily_token_limit,
                "monthly_token_limit": row.monthly_token_limit,
                "enabled": bool(row.enabled),
                "remark": row.remark,
                "create_time": str(row.create_time) if row.create_time else None,
                "update_time": str(row.update_time) if row.update_time else None,
            }
    return None


def _compute_budget_status(tenant_id: int, today_usage: UsageDetailVO, month_usage: UsageDetailVO) -> BudgetStatusVO:
    """计算预算状态"""
    budget = _get_budget(tenant_id)
    if not budget or not budget["enabled"]:
        return BudgetStatusVO(allowed=True, daily_remaining=-1, monthly_remaining=-1)

    daily_limit = budget["daily_token_limit"]
    monthly_limit = budget["monthly_token_limit"]

    daily_remaining = -1
    monthly_remaining = -1
    allowed = True
    reason = None

    if daily_limit > 0:
        daily_remaining = max(0, daily_limit - today_usage.total_tokens)
        if daily_remaining == 0:
            allowed = False
            reason = "今日Token用量已达上限"

    if monthly_limit > 0:
        monthly_remaining = max(0, monthly_limit - month_usage.total_tokens)
        if monthly_remaining == 0:
            allowed = False
            reason = "本月Token用量已达上限"

    return BudgetStatusVO(
        allowed=allowed,
        daily_remaining=daily_remaining,
        monthly_remaining=monthly_remaining,
        reason=reason
    )


# ========== Usage API ==========

@router.get("/usage/summary", response_model=CommonResult[TokenUsageSummaryVO])
async def get_usage_summary(user: UserInfo = Depends(get_current_user)):
    """获取Token用量摘要"""
    tenant_id = user.tenant_id or 1

    today = _get_today_usage(tenant_id)
    this_month = _get_month_usage(tenant_id)
    budget_status = _compute_budget_status(tenant_id, today, this_month)

    return CommonResult.success(TokenUsageSummaryVO(
        today=today,
        this_month=this_month,
        budget=budget_status
    ))


# ========== Budget API ==========

@router.get("/budget/list", response_model=CommonResult[BudgetListVO])
async def get_budget_list(
    page: int = 1,
    page_size: int = 20,
    user: UserInfo = Depends(get_current_user)
):
    """获取预算列表"""
    offset = (page - 1) * page_size

    with get_connection() as conn:
        # 总数
        count_result = conn.execute(text(
            "SELECT COUNT(*) as cnt FROM bio_ai_token_budget WHERE deleted = 0"
        ))
        total = int(count_result.fetchone().cnt)

        # 列表
        result = conn.execute(text("""
            SELECT tenant_id, daily_token_limit, monthly_token_limit, enabled, remark, create_time, update_time
            FROM bio_ai_token_budget
            WHERE deleted = 0
            ORDER BY update_time DESC
            LIMIT :limit OFFSET :offset
        """), {"limit": page_size, "offset": offset})

        items = []
        for row in result.fetchall():
            items.append(TenantBudgetVO(
                tenant_id=row.tenant_id,
                daily_token_limit=row.daily_token_limit,
                monthly_token_limit=row.monthly_token_limit,
                enabled=bool(row.enabled),
                remark=row.remark,
                create_time=str(row.create_time) if row.create_time else None,
                update_time=str(row.update_time) if row.update_time else None,
            ))

    return CommonResult.success(BudgetListVO(
        total=total,
        page=page,
        page_size=page_size,
        items=items
    ))


@router.get("/budget/{tenant_id}", response_model=CommonResult)
async def get_tenant_budget(tenant_id: int, user: UserInfo = Depends(get_current_user)):
    """获取指定租户预算"""
    budget = _get_budget(tenant_id)
    if not budget:
        return CommonResult.success(None)

    # 附加用量数据
    today = _get_today_usage(tenant_id)
    month = _get_month_usage(tenant_id)

    return CommonResult.success({
        "budget": budget,
        "daily_usage": {
            "total_tokens": today.total_tokens,
            "total_prompt_tokens": today.prompt_tokens,
            "total_completion_tokens": today.completion_tokens,
            "total_requests": today.total_requests,
        },
        "monthly_usage": {
            "total_tokens": month.total_tokens,
            "total_prompt_tokens": month.prompt_tokens,
            "total_completion_tokens": month.completion_tokens,
            "total_requests": month.total_requests,
        }
    })


@router.post("/budget", response_model=CommonResult[bool])
async def save_tenant_budget(request: TenantBudgetVO, user: UserInfo = Depends(get_current_user)):
    """创建或更新预算配置"""
    with get_connection() as conn:
        # 检查是否已存在
        existing = conn.execute(text(
            "SELECT id FROM bio_ai_token_budget WHERE tenant_id = :tid AND deleted = 0"
        ), {"tid": request.tenant_id}).fetchone()

        if existing:
            conn.execute(text("""
                UPDATE bio_ai_token_budget
                SET daily_token_limit = :daily, monthly_token_limit = :monthly,
                    enabled = :enabled, remark = :remark, update_time = NOW()
                WHERE tenant_id = :tid AND deleted = 0
            """), {
                "tid": request.tenant_id,
                "daily": request.daily_token_limit,
                "monthly": request.monthly_token_limit,
                "enabled": 1 if request.enabled else 0,
                "remark": request.remark,
            })
        else:
            conn.execute(text("""
                INSERT INTO bio_ai_token_budget (tenant_id, daily_token_limit, monthly_token_limit, enabled, remark, create_time, update_time)
                VALUES (:tid, :daily, :monthly, :enabled, :remark, NOW(), NOW())
            """), {
                "tid": request.tenant_id,
                "daily": request.daily_token_limit,
                "monthly": request.monthly_token_limit,
                "enabled": 1 if request.enabled else 0,
                "remark": request.remark,
            })

    logger.info(f"Saved budget for tenant {request.tenant_id}")
    return CommonResult.success(True)


@router.delete("/budget/{tenant_id}", response_model=CommonResult[bool])
async def delete_tenant_budget(tenant_id: int, user: UserInfo = Depends(get_current_user)):
    """删除预算配置"""
    with get_connection() as conn:
        result = conn.execute(text("""
            UPDATE bio_ai_token_budget SET deleted = 1, update_time = NOW()
            WHERE tenant_id = :tid AND deleted = 0
        """), {"tid": tenant_id})

        if result.rowcount == 0:
            raise HTTPException(status_code=404, detail="Budget not found")

    logger.info(f"Deleted budget for tenant {tenant_id}")
    return CommonResult.success(True)


# ========== Token记录函数（供其他模块调用） ==========

def record_token_usage(
    tenant_id: int,
    model: str,
    prompt_tokens: int,
    completion_tokens: int,
    user_id: int = None,
    request_type: str = "chat",
    conversation_id: str = None
):
    """记录Token用量（供chat等模块调用）"""
    total_tokens = prompt_tokens + completion_tokens
    try:
        with get_connection() as conn:
            conn.execute(text("""
                INSERT INTO bio_ai_token_usage 
                (tenant_id, user_id, model, prompt_tokens, completion_tokens, total_tokens, request_type, conversation_id, create_time)
                VALUES (:tenant_id, :user_id, :model, :prompt, :completion, :total, :req_type, :conv_id, NOW())
            """), {
                "tenant_id": tenant_id,
                "user_id": user_id,
                "model": model,
                "prompt": prompt_tokens,
                "completion": completion_tokens,
                "total": total_tokens,
                "req_type": request_type,
                "conv_id": conversation_id,
            })
        logger.debug(f"Recorded token usage: tenant={tenant_id}, model={model}, tokens={total_tokens}")
    except Exception as e:
        logger.warning(f"Failed to record token usage: {e}")
