"""
Token Usage Tracking & Budget Enforcement (Phase 2 — Task 2.8)

Tracks LLM token usage per tenant and enforces configurable daily/monthly limits.

DB table: bio_ai_token_usage
  - id BIGINT AUTO_INCREMENT PRIMARY KEY
  - tenant_id BIGINT NOT NULL
  - date DATE NOT NULL          -- aggregation date
  - model VARCHAR(64)
  - prompt_tokens BIGINT DEFAULT 0
  - completion_tokens BIGINT DEFAULT 0
  - request_count INT DEFAULT 0
  - UNIQUE KEY uk_tenant_date_model (tenant_id, date, model)
"""

from datetime import date, datetime, timedelta
from typing import Dict, Any, Optional, List

from sqlalchemy import text

from app.core.config import settings
from app.core.logging import get_logger

logger = get_logger(__name__)

# Default budget: 0 means unlimited
DEFAULT_DAILY_TOKEN_LIMIT = 0
DEFAULT_MONTHLY_TOKEN_LIMIT = 0

_DB_TABLE = "bio_ai_token_usage"
_BUDGET_TABLE = "bio_ai_token_budget"


def _get_engine():
    from app.api.v1.db_service import get_db_engine
    return get_db_engine()


def db_ensure_token_usage_table():
    """Create the token usage table if it doesn't exist."""
    engine = _get_engine()
    
    # Token usage tracking table
    ddl_usage = f"""
    CREATE TABLE IF NOT EXISTS {_DB_TABLE} (
        id BIGINT AUTO_INCREMENT PRIMARY KEY,
        tenant_id BIGINT NOT NULL,
        `date` DATE NOT NULL,
        model VARCHAR(64) NOT NULL DEFAULT 'unknown',
        prompt_tokens BIGINT NOT NULL DEFAULT 0,
        completion_tokens BIGINT NOT NULL DEFAULT 0,
        request_count INT NOT NULL DEFAULT 0,
        created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
        updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        UNIQUE KEY uk_tenant_date_model (tenant_id, `date`, model)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
    """
    
    # Tenant budget configuration table
    ddl_budget = f"""
    CREATE TABLE IF NOT EXISTS {_BUDGET_TABLE} (
        id BIGINT AUTO_INCREMENT PRIMARY KEY,
        tenant_id BIGINT NOT NULL UNIQUE,
        daily_token_limit BIGINT NOT NULL DEFAULT 0 COMMENT '0=unlimited',
        monthly_token_limit BIGINT NOT NULL DEFAULT 0 COMMENT '0=unlimited',
        enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '1=enabled, 0=disabled',
        remark VARCHAR(255) DEFAULT NULL,
        creator VARCHAR(64) DEFAULT NULL,
        create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
        updater VARCHAR(64) DEFAULT NULL,
        update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        deleted TINYINT(1) NOT NULL DEFAULT 0
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户Token预算配置'
    """
    
    with engine.connect() as conn:
        conn.execute(text(ddl_usage))
        conn.execute(text(ddl_budget))
        conn.commit()
    logger.info(f"Ensured {_DB_TABLE} and {_BUDGET_TABLE} tables exist")


def record_token_usage(
    tenant_id: int,
    model: str,
    prompt_tokens: int,
    completion_tokens: int,
) -> None:
    """
    Record token usage for a tenant (upsert — increment counters).
    
    Called after each LLM call in the model gateway.
    """
    if prompt_tokens <= 0 and completion_tokens <= 0:
        return
    
    today = date.today().isoformat()
    engine = _get_engine()
    
    upsert_sql = text(f"""
        INSERT INTO {_DB_TABLE} (tenant_id, `date`, model, prompt_tokens, completion_tokens, request_count)
        VALUES (:tid, :dt, :model, :pt, :ct, 1)
        ON DUPLICATE KEY UPDATE
            prompt_tokens = prompt_tokens + :pt,
            completion_tokens = completion_tokens + :ct,
            request_count = request_count + 1
    """)
    
    try:
        with engine.connect() as conn:
            conn.execute(upsert_sql, {
                "tid": tenant_id, "dt": today, "model": model or "unknown",
                "pt": prompt_tokens, "ct": completion_tokens
            })
            conn.commit()
    except Exception as e:
        logger.warning(f"Failed to record token usage: {e}")


def get_daily_usage(tenant_id: int, dt: Optional[date] = None) -> Dict[str, Any]:
    """Get token usage for a tenant on a specific date."""
    dt = dt or date.today()
    engine = _get_engine()
    
    sql = text(f"""
        SELECT model,
               COALESCE(SUM(prompt_tokens), 0) AS prompt_tokens,
               COALESCE(SUM(completion_tokens), 0) AS completion_tokens,
               COALESCE(SUM(request_count), 0) AS request_count
        FROM {_DB_TABLE}
        WHERE tenant_id = :tid AND `date` = :dt
        GROUP BY model
    """)
    
    try:
        with engine.connect() as conn:
            rows = conn.execute(sql, {"tid": tenant_id, "dt": dt.isoformat()}).fetchall()
        
        total_prompt = 0
        total_completion = 0
        total_requests = 0
        models = []
        for row in rows:
            pt = int(row[1])
            ct = int(row[2])
            rc = int(row[3])
            total_prompt += pt
            total_completion += ct
            total_requests += rc
            models.append({
                "model": row[0],
                "prompt_tokens": pt,
                "completion_tokens": ct,
                "total_tokens": pt + ct,
                "request_count": rc,
            })
        
        return {
            "tenant_id": tenant_id,
            "date": dt.isoformat(),
            "total_prompt_tokens": total_prompt,
            "total_completion_tokens": total_completion,
            "total_tokens": total_prompt + total_completion,
            "total_requests": total_requests,
            "models": models,
        }
    except Exception as e:
        logger.warning(f"Failed to get daily usage: {e}")
        return {"tenant_id": tenant_id, "date": dt.isoformat(), "total_tokens": 0, "total_requests": 0, "models": []}


def get_monthly_usage(tenant_id: int, year: int = None, month: int = None) -> Dict[str, Any]:
    """Get token usage for a tenant for a specific month."""
    now = datetime.now()
    year = year or now.year
    month = month or now.month
    
    start_date = date(year, month, 1)
    if month == 12:
        end_date = date(year + 1, 1, 1)
    else:
        end_date = date(year, month + 1, 1)
    
    engine = _get_engine()
    sql = text(f"""
        SELECT COALESCE(SUM(prompt_tokens), 0),
               COALESCE(SUM(completion_tokens), 0),
               COALESCE(SUM(request_count), 0)
        FROM {_DB_TABLE}
        WHERE tenant_id = :tid AND `date` >= :start AND `date` < :end
    """)
    
    try:
        with engine.connect() as conn:
            row = conn.execute(sql, {
                "tid": tenant_id,
                "start": start_date.isoformat(),
                "end": end_date.isoformat()
            }).fetchone()
        
        pt = int(row[0]) if row else 0
        ct = int(row[1]) if row else 0
        rc = int(row[2]) if row else 0
        
        return {
            "tenant_id": tenant_id,
            "year": year,
            "month": month,
            "total_prompt_tokens": pt,
            "total_completion_tokens": ct,
            "total_tokens": pt + ct,
            "total_requests": rc,
        }
    except Exception as e:
        logger.warning(f"Failed to get monthly usage: {e}")
        return {"tenant_id": tenant_id, "year": year, "month": month, "total_tokens": 0, "total_requests": 0}


def get_tenant_budget(tenant_id: int) -> Optional[Dict[str, Any]]:
    """
    Get budget configuration for a specific tenant.
    
    Returns None if no budget is configured (unlimited).
    """
    engine = _get_engine()
    sql = text(f"""
        SELECT tenant_id, daily_token_limit, monthly_token_limit, enabled, remark
        FROM {_BUDGET_TABLE}
        WHERE tenant_id = :tid AND deleted = 0
    """)
    
    try:
        with engine.connect() as conn:
            row = conn.execute(sql, {"tid": tenant_id}).fetchone()
        
        if not row:
            return None
        
        return {
            "tenant_id": int(row[0]),
            "daily_token_limit": int(row[1]),
            "monthly_token_limit": int(row[2]),
            "enabled": bool(row[3]),
            "remark": row[4],
        }
    except Exception as e:
        logger.warning(f"Failed to get tenant budget: {e}")
        return None


def set_tenant_budget(
    tenant_id: int,
    daily_limit: int = 0,
    monthly_limit: int = 0,
    enabled: bool = True,
    remark: str = None,
    updater: str = None,
) -> bool:
    """
    Set or update budget configuration for a tenant.
    
    Args:
        tenant_id: Tenant ID
        daily_limit: Daily token limit (0 = unlimited)
        monthly_limit: Monthly token limit (0 = unlimited)
        enabled: Whether budget enforcement is enabled
        remark: Optional description
        updater: User who made the change
    
    Returns:
        True if successful
    """
    engine = _get_engine()
    upsert_sql = text(f"""
        INSERT INTO {_BUDGET_TABLE} (tenant_id, daily_token_limit, monthly_token_limit, enabled, remark, creator, updater)
        VALUES (:tid, :daily, :monthly, :enabled, :remark, :updater, :updater)
        ON DUPLICATE KEY UPDATE
            daily_token_limit = :daily,
            monthly_token_limit = :monthly,
            enabled = :enabled,
            remark = :remark,
            updater = :updater
    """)
    
    try:
        with engine.connect() as conn:
            conn.execute(upsert_sql, {
                "tid": tenant_id,
                "daily": daily_limit,
                "monthly": monthly_limit,
                "enabled": 1 if enabled else 0,
                "remark": remark,
                "updater": updater or "system",
            })
            conn.commit()
        logger.info(f"Set budget for tenant {tenant_id}: daily={daily_limit}, monthly={monthly_limit}")
        return True
    except Exception as e:
        logger.error(f"Failed to set tenant budget: {e}")
        return False


def delete_tenant_budget(tenant_id: int) -> bool:
    """Soft delete budget configuration for a tenant (resets to unlimited)."""
    engine = _get_engine()
    sql = text(f"UPDATE {_BUDGET_TABLE} SET deleted = 1 WHERE tenant_id = :tid")
    
    try:
        with engine.connect() as conn:
            conn.execute(sql, {"tid": tenant_id})
            conn.commit()
        return True
    except Exception as e:
        logger.error(f"Failed to delete tenant budget: {e}")
        return False


def list_tenant_budgets(page: int = 1, page_size: int = 20) -> Dict[str, Any]:
    """List all tenant budget configurations."""
    engine = _get_engine()
    offset = (page - 1) * page_size
    
    count_sql = text(f"SELECT COUNT(*) FROM {_BUDGET_TABLE} WHERE deleted = 0")
    list_sql = text(f"""
        SELECT tenant_id, daily_token_limit, monthly_token_limit, enabled, remark, create_time, update_time
        FROM {_BUDGET_TABLE}
        WHERE deleted = 0
        ORDER BY tenant_id
        LIMIT :limit OFFSET :offset
    """)
    
    try:
        with engine.connect() as conn:
            total = conn.execute(count_sql).scalar() or 0
            rows = conn.execute(list_sql, {"limit": page_size, "offset": offset}).fetchall()
        
        items = []
        for row in rows:
            items.append({
                "tenant_id": int(row[0]),
                "daily_token_limit": int(row[1]),
                "monthly_token_limit": int(row[2]),
                "enabled": bool(row[3]),
                "remark": row[4],
                "create_time": str(row[5]) if row[5] else None,
                "update_time": str(row[6]) if row[6] else None,
            })
        
        return {
            "total": total,
            "page": page,
            "page_size": page_size,
            "items": items,
        }
    except Exception as e:
        logger.error(f"Failed to list tenant budgets: {e}")
        return {"total": 0, "page": page, "page_size": page_size, "items": []}


def check_budget(tenant_id: int, daily_limit: int = None, monthly_limit: int = None) -> Dict[str, Any]:
    """
    Check if a tenant has exceeded their token budget.
    
    Reads limits from database if not provided explicitly.
    
    Args:
        tenant_id: Tenant to check
        daily_limit: Override daily limit (None = read from DB)
        monthly_limit: Override monthly limit (None = read from DB)
    
    Returns:
        Dict with 'allowed', 'daily_remaining', 'monthly_remaining'
    """
    # Read from DB if not provided
    if daily_limit is None or monthly_limit is None:
        budget_config = get_tenant_budget(tenant_id)
        if budget_config and budget_config.get("enabled", True):
            daily_limit = daily_limit if daily_limit is not None else budget_config.get("daily_token_limit", 0)
            monthly_limit = monthly_limit if monthly_limit is not None else budget_config.get("monthly_token_limit", 0)
        else:
            daily_limit = daily_limit if daily_limit is not None else DEFAULT_DAILY_TOKEN_LIMIT
            monthly_limit = monthly_limit if monthly_limit is not None else DEFAULT_MONTHLY_TOKEN_LIMIT
    
    result = {"allowed": True, "daily_remaining": -1, "monthly_remaining": -1, "reason": "", "daily_limit": daily_limit, "monthly_limit": monthly_limit}
    
    if daily_limit > 0:
        daily = get_daily_usage(tenant_id)
        daily_used = daily.get("total_tokens", 0)
        result["daily_remaining"] = max(0, daily_limit - daily_used)
        if daily_used >= daily_limit:
            result["allowed"] = False
            result["reason"] = f"Daily token limit exceeded ({daily_used}/{daily_limit})"
            return result
    
    if monthly_limit > 0:
        monthly = get_monthly_usage(tenant_id)
        monthly_used = monthly.get("total_tokens", 0)
        result["monthly_remaining"] = max(0, monthly_limit - monthly_used)
        if monthly_used >= monthly_limit:
            result["allowed"] = False
            result["reason"] = f"Monthly token limit exceeded ({monthly_used}/{monthly_limit})"
            return result
    
    return result


def get_usage_summary(tenant_id: int) -> Dict[str, Any]:
    """Get a comprehensive usage summary for the API endpoint."""
    today = get_daily_usage(tenant_id)
    monthly = get_monthly_usage(tenant_id)
    budget = check_budget(tenant_id)
    
    return {
        "today": today,
        "this_month": monthly,
        "budget": budget,
    }
