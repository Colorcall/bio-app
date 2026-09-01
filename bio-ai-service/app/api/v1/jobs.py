from typing import List, Optional

from fastapi import APIRouter, Depends, Query, Request

from app.core.auth import get_current_user, TokenPayload
from app.core.response import CommonResult, ErrorCode
from app.core.job_queue import get_job_queue
from app.api.v1.db_service import db_get_job, db_list_jobs, db_count_jobs
from app.models.job import (
    JobCreateRequest,
    JobCreateResponse,
    JobInfo,
    JobRetryResponse,
    JobCancelResponse,
    JobStatus,
    JobListResponse,
)


router = APIRouter()


@router.post("/jobs", response_model=CommonResult[JobCreateResponse])
async def create_job(
    payload: JobCreateRequest,
    request: Request,
    user: TokenPayload = Depends(get_current_user),
):
    idempotency_key = request.headers.get("Idempotency-Key")

    job_payload = dict(payload.payload or {})
    job_payload.setdefault("tenant_id", user.tenant_id)
    job_payload.setdefault("user_id", user.user_id)

    job = await get_job_queue().create_and_enqueue(
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        job_type=payload.type,
        payload=job_payload,
        idempotency_key=idempotency_key,
    )

    return CommonResult.success(
        data=JobCreateResponse(job_id=job["id"], status=JobStatus(job["status"]))
    )


@router.get("/jobs/{job_id}", response_model=CommonResult[JobInfo])
async def get_job(
    job_id: str,
    user: TokenPayload = Depends(get_current_user),
):
    job = db_get_job(job_id, user.tenant_id)
    if not job:
        return CommonResult.error(ErrorCode.NOT_FOUND, "Job 不存在")

    return CommonResult.success(
        data=JobInfo(
            id=job["id"],
            tenant_id=job["tenant_id"],
            type=job["type"],
            status=JobStatus(job["status"]),
            progress=job.get("progress", 0),
            payload=job.get("payload") or {},
            result=job.get("result"),
            error=job.get("error"),
            created_at=job.get("created_at"),
            updated_at=job.get("updated_at"),
        )
    )


@router.get("/jobs", response_model=CommonResult[JobListResponse])
async def list_jobs(
    type: Optional[str] = Query(default=None, description="Job 类型"),
    status: Optional[str] = Query(default=None, description="Job 状态"),
    limit: int = Query(default=50, ge=1, le=200),
    offset: int = Query(default=0, ge=0),
    user: TokenPayload = Depends(get_current_user),
):
    total = db_count_jobs(
        tenant_id=user.tenant_id,
        job_type=type,
        status=status,
    )
    rows = db_list_jobs(
        tenant_id=user.tenant_id,
        job_type=type,
        status=status,
        limit=limit,
        offset=offset,
    )

    items = [
        JobInfo(
            id=row["id"],
            tenant_id=row["tenant_id"],
            type=row["type"],
            status=JobStatus(row["status"]),
            progress=row.get("progress", 0),
            payload=row.get("payload") or {},
            result=row.get("result"),
            error=row.get("error"),
            created_at=row.get("created_at"),
            updated_at=row.get("updated_at"),
        )
        for row in rows
    ]

    return CommonResult.success(data=JobListResponse(items=items, total=total))


@router.post("/jobs/{job_id}/cancel", response_model=CommonResult[JobCancelResponse])
async def cancel_job(
    job_id: str,
    user: TokenPayload = Depends(get_current_user),
):
    await get_job_queue().cancel(user.tenant_id, job_id)
    job = db_get_job(job_id, user.tenant_id)
    if not job:
        return CommonResult.error(ErrorCode.NOT_FOUND, "Job 不存在")
    return CommonResult.success(
        data=JobCancelResponse(job_id=job_id, status=JobStatus(job["status"]))
    )


@router.post("/jobs/{job_id}/retry", response_model=CommonResult[JobRetryResponse])
async def retry_job(
    job_id: str,
    user: TokenPayload = Depends(get_current_user),
):
    ok = await get_job_queue().retry(user.tenant_id, job_id)
    if not ok:
        job = db_get_job(job_id, user.tenant_id)
        if not job:
            return CommonResult.error(ErrorCode.NOT_FOUND, "Job 不存在")

    job = db_get_job(job_id, user.tenant_id)
    if not job:
        return CommonResult.error(ErrorCode.NOT_FOUND, "Job 不存在")

    return CommonResult.success(
        data=JobRetryResponse(job_id=job_id, status=JobStatus(job["status"]))
    )
