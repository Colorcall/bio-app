"""
异步任务队列

使用内存队列实现简单的后台任务处理
适用于单实例部署，如需分布式可升级为Celery/Redis队列
"""

import asyncio
import uuid
from datetime import datetime
from enum import Enum
from typing import Dict, Any, Optional, Callable, Awaitable
from dataclasses import dataclass, field
from concurrent.futures import ThreadPoolExecutor

from app.core.logging import get_logger


logger = get_logger(__name__)


class TaskStatus(str, Enum):
    """任务状态"""
    PENDING = "pending"      # 等待执行
    RUNNING = "running"      # 执行中
    COMPLETED = "completed"  # 完成
    FAILED = "failed"        # 失败


@dataclass
class TaskInfo:
    """任务信息"""
    id: str
    task_type: str
    status: TaskStatus
    progress: int = 0           # 进度 0-100
    message: str = ""           # 状态消息
    result: Any = None          # 执行结果
    error: Optional[str] = None # 错误信息
    created_at: datetime = field(default_factory=datetime.now)
    started_at: Optional[datetime] = None
    completed_at: Optional[datetime] = None
    metadata: Dict[str, Any] = field(default_factory=dict)


class TaskQueue:
    """
    异步任务队列
    
    使用线程池执行CPU密集型任务（如嵌入向量计算）
    """
    
    def __init__(self, max_workers: int = 4):
        self.tasks: Dict[str, TaskInfo] = {}
        self.executor = ThreadPoolExecutor(max_workers=max_workers)
        self._lock = asyncio.Lock()
    
    async def submit(
        self,
        task_type: str,
        func: Callable,
        *args,
        metadata: Dict[str, Any] = None,
        **kwargs
    ) -> str:
        """
        提交任务到队列
        
        Args:
            task_type: 任务类型
            func: 执行函数（同步函数）
            *args: 函数参数
            metadata: 任务元数据
            **kwargs: 函数关键字参数
            
        Returns:
            任务ID
        """
        task_id = str(uuid.uuid4())
        
        task = TaskInfo(
            id=task_id,
            task_type=task_type,
            status=TaskStatus.PENDING,
            message="任务已提交，等待执行",
            metadata=metadata or {}
        )
        
        async with self._lock:
            self.tasks[task_id] = task
        
        # 在后台执行任务
        asyncio.create_task(self._execute_task(task_id, func, *args, **kwargs))
        
        logger.info(f"Task submitted: {task_id} ({task_type})")
        return task_id
    
    async def _execute_task(
        self,
        task_id: str,
        func: Callable,
        *args,
        **kwargs
    ):
        """执行任务"""
        task = self.tasks.get(task_id)
        if not task:
            return
        
        try:
            # 更新状态为执行中
            async with self._lock:
                task.status = TaskStatus.RUNNING
                task.started_at = datetime.now()
                task.message = "正在处理..."
                task.progress = 10
            
            # 在线程池中执行同步函数
            loop = asyncio.get_event_loop()
            
            # 注入进度回调
            def progress_callback(progress: int, message: str = None):
                task.progress = min(progress, 99)  # 保留最后1%给完成状态
                if message:
                    task.message = message
            
            kwargs['_progress_callback'] = progress_callback
            
            result = await loop.run_in_executor(
                self.executor,
                lambda: func(*args, **kwargs)
            )
            
            # 更新状态为完成
            async with self._lock:
                task.status = TaskStatus.COMPLETED
                task.completed_at = datetime.now()
                task.progress = 100
                task.message = "处理完成"
                task.result = result
            
            logger.info(f"Task completed: {task_id}")
            
        except Exception as e:
            # 更新状态为失败
            async with self._lock:
                task.status = TaskStatus.FAILED
                task.completed_at = datetime.now()
                task.error = str(e)
                task.message = f"处理失败: {str(e)}"
            
            logger.error(f"Task failed: {task_id} - {e}")
    
    async def get_task(self, task_id: str) -> Optional[TaskInfo]:
        """获取任务信息"""
        return self.tasks.get(task_id)
    
    async def get_tasks_by_type(self, task_type: str) -> list:
        """获取指定类型的任务"""
        return [t for t in self.tasks.values() if t.task_type == task_type]
    
    async def cleanup_old_tasks(self, max_age_hours: int = 24):
        """清理旧任务"""
        now = datetime.now()
        to_delete = []
        
        async with self._lock:
            for task_id, task in self.tasks.items():
                if task.completed_at:
                    age = (now - task.completed_at).total_seconds() / 3600
                    if age > max_age_hours:
                        to_delete.append(task_id)
            
            for task_id in to_delete:
                del self.tasks[task_id]
        
        if to_delete:
            logger.info(f"Cleaned up {len(to_delete)} old tasks")


# 全局任务队列实例
_task_queue: Optional[TaskQueue] = None


def get_task_queue() -> TaskQueue:
    """获取任务队列"""
    global _task_queue
    if _task_queue is None:
        _task_queue = TaskQueue(max_workers=4)
    return _task_queue
