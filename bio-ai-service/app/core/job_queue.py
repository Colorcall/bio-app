from __future__ import annotations

import asyncio
import time
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass
from typing import Any, Callable, Dict, Optional

from tenacity import retry, stop_after_attempt, wait_exponential, retry_if_exception_type

from app.core.logging import get_logger
from app.api.v1.db_service import (
    db_create_job,
    db_get_job_any,
    db_get_job,
    db_get_job_by_idempotency_key,
    db_update_job,
    db_cancel_job,
    db_retry_job,
)


logger = get_logger(__name__)


@dataclass
class JobHandlerContext:
    job_id: str
    tenant_id: int
    user_id: Optional[int]
    payload: Dict[str, Any]


JobHandler = Callable[[JobHandlerContext, Callable[[int, Optional[str]], None]], Dict[str, Any]]


class JobQueue:
    def __init__(self, max_workers: int = 4, max_concurrency: int = 2, retry_attempts: int = 3):
        self._queue: asyncio.Queue[str] = asyncio.Queue()
        self._executor = ThreadPoolExecutor(max_workers=max_workers)
        self._max_concurrency = max_concurrency
        self._retry_attempts = retry_attempts

        self._consumer_task: Optional[asyncio.Task] = None
        self._stop_event = asyncio.Event()
        self._handlers: Dict[str, JobHandler] = {}
        self._running_tasks: set = set()  # Track running tasks to prevent orphans

    def register_handler(self, job_type: str, handler: JobHandler) -> None:
        self._handlers[job_type] = handler

    async def start(self) -> None:
        if self._consumer_task is not None:
            return

        self._stop_event.clear()
        self._consumer_task = asyncio.create_task(self._consume_loop())
        logger.info("JobQueue started")

    async def stop(self) -> None:
        if self._consumer_task is None:
            return

        self._stop_event.set()
        self._consumer_task.cancel()
        try:
            await self._consumer_task
        except Exception:
            pass
        self._consumer_task = None

        # Wait for running tasks to complete (with timeout)
        if self._running_tasks:
            logger.info(f"Waiting for {len(self._running_tasks)} running tasks to complete...")
            try:
                await asyncio.wait_for(
                    asyncio.gather(*self._running_tasks, return_exceptions=True),
                    timeout=30.0
                )
            except asyncio.TimeoutError:
                logger.warning("Timeout waiting for tasks, forcing shutdown")
            self._running_tasks.clear()

        self._executor.shutdown(wait=False, cancel_futures=True)
        logger.info("JobQueue stopped")

    async def enqueue(self, job_id: str) -> None:
        await self._queue.put(job_id)

    async def create_and_enqueue(
        self,
        tenant_id: int,
        user_id: Optional[int],
        job_type: str,
        payload: Dict[str, Any],
        idempotency_key: Optional[str] = None,
    ) -> Dict[str, Any]:
        if idempotency_key:
            existing = db_get_job_by_idempotency_key(tenant_id, idempotency_key)
            if existing:
                return existing

        job = db_create_job(
            tenant_id=tenant_id,
            job_type=job_type,
            payload=payload,
            created_by=user_id,
            idempotency_key=idempotency_key,
        )
        await self.enqueue(job["id"])
        return job

    async def cancel(self, tenant_id: int, job_id: str) -> bool:
        return db_cancel_job(job_id, tenant_id)

    async def retry(self, tenant_id: int, job_id: str) -> bool:
        ok = db_retry_job(job_id, tenant_id)
        if ok:
            await self.enqueue(job_id)
        return ok

    async def _consume_loop(self) -> None:
        sem = asyncio.Semaphore(self._max_concurrency)

        async def _run_one(job_id: str) -> None:
            async with sem:
                await self._execute_job(job_id)

        while not self._stop_event.is_set():
            try:
                # Use wait_for to allow checking stop_event periodically
                job_id = await asyncio.wait_for(self._queue.get(), timeout=1.0)
            except asyncio.TimeoutError:
                continue
            
            task = asyncio.create_task(_run_one(job_id))
            self._running_tasks.add(task)
            task.add_done_callback(self._running_tasks.discard)

    async def _execute_job(self, job_id: str) -> None:
        try:
            job_any = db_get_job_any(job_id)
            if not job_any:
                return

            tenant_id = int(job_any.get("tenant_id") or 1)
            job = db_get_job(job_id, tenant_id)
            if not job:
                return

            if job.get("status") == "canceled":
                return

            handler = self._handlers.get(job.get("type"))
            if handler is None:
                db_update_job(job_id, tenant_id, {"status": "failed", "error": f"No handler for job type: {job.get('type')}"})
                return

            db_update_job(job_id, tenant_id, {"status": "running", "progress": 1})

            last_update_at = 0.0
            last_progress = -1

            def progress_callback(progress: int, message: Optional[str] = None) -> None:
                nonlocal last_update_at, last_progress
                now = time.time()
                progress = max(0, min(int(progress), 99))

                # throttle DB updates
                if progress == last_progress and (now - last_update_at) < 1.0:
                    return

                updates: Dict[str, Any] = {"progress": progress}
                if message:
                    updates["error"] = None
                db_update_job(job_id, tenant_id, updates)
                last_progress = progress
                last_update_at = now

            ctx = JobHandlerContext(
                job_id=job_id,
                tenant_id=tenant_id,
                user_id=None,
                payload=job.get("payload") or {},
            )

            @retry(
                stop=stop_after_attempt(self._retry_attempts),
                wait=wait_exponential(multiplier=0.5, min=0.5, max=5),
                retry=retry_if_exception_type(Exception),
                reraise=True,
            )
            def _run_sync() -> Dict[str, Any]:
                return handler(ctx, progress_callback)

            loop = asyncio.get_event_loop()
            result = await loop.run_in_executor(self._executor, _run_sync)

            db_update_job(job_id, tenant_id, {"status": "completed", "progress": 100, "result": result, "error": None})

        except Exception as e:
            try:
                if 'tenant_id' in locals():
                    db_update_job(job_id, tenant_id, {"status": "failed", "error": str(e)[:500]})
            except Exception:
                pass
            logger.error(f"Job execution failed: job_id={job_id}, error={e}")


_job_queue: Optional[JobQueue] = None


def get_job_queue() -> JobQueue:
    global _job_queue
    if _job_queue is None:
        q = JobQueue()

        # default handlers
        from app.services.knowledge_service import get_knowledge_service

        def _document_process_handler(ctx: JobHandlerContext, progress: Callable[[int, Optional[str]], None]) -> Dict[str, Any]:
            service = get_knowledge_service()
            doc_id = ctx.payload.get("doc_id")
            tenant_id = int(ctx.payload.get("tenant_id") or ctx.tenant_id)
            if not doc_id:
                raise ValueError("payload.doc_id is required")

            return service.process_document_with_progress(
                doc_id=doc_id,
                tenant_id=tenant_id,
                _progress_callback=lambda p, msg=None: progress(p, msg),
            )

        q.register_handler("document_process", _document_process_handler)

        # Wiki job handlers
        try:
            from app.wiki.jobs import register_wiki_handlers
            register_wiki_handlers(q)
        except Exception as e:
            logger.warning(f"Wiki job handler registration failed: {e}")

        _job_queue = q

    return _job_queue
