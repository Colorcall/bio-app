"""
依赖健康检查模块

提供 Redis、MySQL、Qdrant、Java API 的健康状态探测
"""

import asyncio
import time
from typing import Dict, Optional
from dataclasses import dataclass
from enum import Enum

import httpx

from app.core.config import settings
from app.core.logging import get_logger


logger = get_logger(__name__)


class DependencyStatus(str, Enum):
    """依赖状态"""
    OK = "ok"
    DEGRADED = "degraded"
    DOWN = "down"
    UNKNOWN = "unknown"


@dataclass
class DependencyHealth:
    """单个依赖的健康状态"""
    name: str
    status: DependencyStatus
    latency_ms: Optional[float] = None
    message: Optional[str] = None
    details: Optional[dict] = None

    def to_dict(self) -> dict:
        return {
            "name": self.name,
            "status": self.status.value,
            "latency_ms": self.latency_ms,
            "message": self.message,
            "details": self.details,
        }


class HealthChecker:
    """健康检查器"""

    def __init__(self, timeout: float = 5.0):
        self.timeout = timeout

    async def check_redis(self) -> DependencyHealth:
        """检查 Redis 连接"""
        start = time.perf_counter()
        try:
            from app.core.auth import get_token_validator
            validator = get_token_validator()
            if validator.is_connected():
                latency = (time.perf_counter() - start) * 1000
                return DependencyHealth(
                    name="redis",
                    status=DependencyStatus.OK,
                    latency_ms=round(latency, 2),
                    message="Connected",
                    details={"url": self._mask_url(settings.oauth_redis_url)}
                )
            else:
                return DependencyHealth(
                    name="redis",
                    status=DependencyStatus.DOWN,
                    message="Ping failed",
                    details={"url": self._mask_url(settings.oauth_redis_url)}
                )
        except Exception as e:
            latency = (time.perf_counter() - start) * 1000
            logger.warning(f"Redis health check failed: {e}")
            return DependencyHealth(
                name="redis",
                status=DependencyStatus.DOWN,
                latency_ms=round(latency, 2),
                message=str(e)[:100]
            )

    async def check_mysql(self) -> DependencyHealth:
        """检查 MySQL 连接"""
        start = time.perf_counter()
        try:
            from sqlalchemy import create_engine, text
            engine = create_engine(
                settings.bio_ai_db_url,
                pool_pre_ping=True,
                pool_size=1,
                max_overflow=0,
                connect_args={"connect_timeout": int(self.timeout)}
            )
            with engine.connect() as conn:
                conn.execute(text("SELECT 1"))
            latency = (time.perf_counter() - start) * 1000
            engine.dispose()
            return DependencyHealth(
                name="mysql",
                status=DependencyStatus.OK,
                latency_ms=round(latency, 2),
                message="Connected",
                details={"database": self._extract_db_name(settings.bio_ai_db_url)}
            )
        except Exception as e:
            latency = (time.perf_counter() - start) * 1000
            logger.warning(f"MySQL health check failed: {e}")
            return DependencyHealth(
                name="mysql",
                status=DependencyStatus.DOWN,
                latency_ms=round(latency, 2),
                message=str(e)[:100]
            )

    async def check_qdrant(self) -> DependencyHealth:
        """检查 Qdrant 连接"""
        start = time.perf_counter()
        try:
            async with httpx.AsyncClient(timeout=self.timeout) as client:
                url = f"http://{settings.qdrant_host}:{settings.qdrant_port}/healthz"
                resp = await client.get(url)
                latency = (time.perf_counter() - start) * 1000
                if resp.status_code == 200:
                    return DependencyHealth(
                        name="qdrant",
                        status=DependencyStatus.OK,
                        latency_ms=round(latency, 2),
                        message="Connected",
                        details={"host": settings.qdrant_host, "port": settings.qdrant_port}
                    )
                else:
                    return DependencyHealth(
                        name="qdrant",
                        status=DependencyStatus.DEGRADED,
                        latency_ms=round(latency, 2),
                        message=f"HTTP {resp.status_code}",
                        details={"host": settings.qdrant_host, "port": settings.qdrant_port}
                    )
        except Exception as e:
            latency = (time.perf_counter() - start) * 1000
            logger.warning(f"Qdrant health check failed: {e}")
            return DependencyHealth(
                name="qdrant",
                status=DependencyStatus.DOWN,
                latency_ms=round(latency, 2),
                message=str(e)[:100]
            )

    async def check_java_api(self) -> DependencyHealth:
        """检查 Java API 连接"""
        start = time.perf_counter()
        try:
            async with httpx.AsyncClient(timeout=self.timeout) as client:
                url = f"{settings.java_api_base}/actuator/health"
                resp = await client.get(url)
                latency = (time.perf_counter() - start) * 1000
                if resp.status_code == 200:
                    return DependencyHealth(
                        name="java_api",
                        status=DependencyStatus.OK,
                        latency_ms=round(latency, 2),
                        message="Connected",
                        details={"base_url": settings.java_api_base}
                    )
                else:
                    return DependencyHealth(
                        name="java_api",
                        status=DependencyStatus.DEGRADED,
                        latency_ms=round(latency, 2),
                        message=f"HTTP {resp.status_code}",
                        details={"base_url": settings.java_api_base}
                    )
        except Exception as e:
            latency = (time.perf_counter() - start) * 1000
            logger.warning(f"Java API health check failed: {e}")
            return DependencyHealth(
                name="java_api",
                status=DependencyStatus.DOWN,
                latency_ms=round(latency, 2),
                message=str(e)[:100]
            )

    async def check_all(self) -> Dict[str, DependencyHealth]:
        """并行检查所有依赖"""
        results = await asyncio.gather(
            self.check_redis(),
            self.check_mysql(),
            self.check_qdrant(),
            self.check_java_api(),
            return_exceptions=True
        )

        deps = {}
        names = ["redis", "mysql", "qdrant", "java_api"]
        for name, result in zip(names, results):
            if isinstance(result, Exception):
                deps[name] = DependencyHealth(
                    name=name,
                    status=DependencyStatus.UNKNOWN,
                    message=str(result)[:100]
                )
            else:
                deps[name] = result
        return deps

    def _mask_url(self, url: str) -> str:
        """遮蔽 URL 中的敏感信息"""
        if "@" in url:
            return url.split("@")[-1]
        return url

    def _extract_db_name(self, url: str) -> str:
        """从 URL 中提取数据库名"""
        try:
            if "/" in url:
                db_part = url.split("/")[-1]
                if "?" in db_part:
                    return db_part.split("?")[0]
                return db_part
        except Exception:
            pass
        return "unknown"


# 全局实例
_health_checker: Optional[HealthChecker] = None


def get_health_checker() -> HealthChecker:
    """获取健康检查器单例"""
    global _health_checker
    if _health_checker is None:
        _health_checker = HealthChecker()
    return _health_checker
