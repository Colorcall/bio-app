from __future__ import annotations

from datetime import datetime
from enum import Enum
from typing import Any, Dict, Optional

from pydantic import BaseModel, Field


class JobStatus(str, Enum):
    PENDING = "pending"
    RUNNING = "running"
    COMPLETED = "completed"
    FAILED = "failed"
    CANCELED = "canceled"


class JobCreateRequest(BaseModel):
    type: str = Field(..., min_length=1, max_length=64)
    payload: Dict[str, Any] = Field(default_factory=dict)


class JobInfo(BaseModel):
    id: str
    tenant_id: int
    type: str
    status: JobStatus
    progress: int = 0
    payload: Dict[str, Any] = Field(default_factory=dict)
    result: Optional[Dict[str, Any]] = None
    error: Optional[str] = None
    created_at: Optional[datetime] = None
    updated_at: Optional[datetime] = None


class JobCreateResponse(BaseModel):
    job_id: str
    status: JobStatus


class JobRetryResponse(BaseModel):
    job_id: str
    status: JobStatus


class JobCancelResponse(BaseModel):
    job_id: str
    status: JobStatus


class JobListResponse(BaseModel):
    items: list[JobInfo]
    total: int
