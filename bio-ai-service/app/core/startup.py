"""
Phase 7: Startup Self-Check Module

Provides startup dependency validation with:
- Parallel dependency health checks
- Configurable fail-fast behavior
- Detailed startup logging
- Version and build information output
"""

import os
import asyncio
import sys
from typing import Dict, List, Optional
from datetime import datetime

from app.core.logging import get_logger
from app.core.config import settings
from app.core.health_checker import (
    get_health_checker,
    DependencyStatus,
    DependencyHealth,
)

logger = get_logger(__name__)

# Version information
SERVICE_NAME = "bio-ai-service"
SERVICE_VERSION = "1.0.0"
BUILD_TIME = os.environ.get("BUILD_TIME", "unknown")
GIT_COMMIT = os.environ.get("GIT_COMMIT", "unknown")


def _format_status_icon(status: DependencyStatus) -> str:
    """Format status with icon for logging"""
    icons = {
        DependencyStatus.OK: "✓",
        DependencyStatus.DEGRADED: "⚠",
        DependencyStatus.DOWN: "✗",
        DependencyStatus.UNKNOWN: "?",
    }
    return icons.get(status, "?")


def _print_banner():
    """Print service startup banner"""
    banner = f"""
╔══════════════════════════════════════════════════════════════════╗
║                    Bio AI Service Startup                        ║
╠══════════════════════════════════════════════════════════════════╣
║  Service:    {SERVICE_NAME:<50} ║
║  Version:    {SERVICE_VERSION:<50} ║
║  Build:      {BUILD_TIME:<50} ║
║  Commit:     {GIT_COMMIT:<50} ║
║  Time:       {datetime.now().isoformat():<50} ║
╚══════════════════════════════════════════════════════════════════╝
"""
    print(banner)
    logger.info(f"Starting {SERVICE_NAME} v{SERVICE_VERSION}")


def _print_dependency_status(deps: Dict[str, DependencyHealth]):
    """Print dependency status table"""
    print("\n┌─────────────────────────────────────────────────────────────────┐")
    print("│                    Dependency Health Check                       │")
    print("├──────────────┬──────────┬────────────┬───────────────────────────┤")
    print("│ Dependency   │ Status   │ Latency    │ Message                   │")
    print("├──────────────┼──────────┼────────────┼───────────────────────────┤")
    
    for name, health in deps.items():
        icon = _format_status_icon(health.status)
        status_str = f"{icon} {health.status.value}"
        latency_str = f"{health.latency_ms:.1f}ms" if health.latency_ms else "N/A"
        msg = (health.message or "")[:25]
        
        print(f"│ {name:<12} │ {status_str:<8} │ {latency_str:<10} │ {msg:<25} │")
    
    print("└──────────────┴──────────┴────────────┴───────────────────────────┘\n")


def _print_config_summary():
    """Print configuration summary"""
    print("┌─────────────────────────────────────────────────────────────────┐")
    print("│                    Configuration Summary                         │")
    print("├─────────────────────────────────────────────────────────────────┤")
    
    # Mask sensitive values
    redis_url = settings.oauth_redis_url.split("@")[-1] if "@" in settings.oauth_redis_url else settings.oauth_redis_url
    db_url = settings.bio_ai_db_url.split("@")[-1] if "@" in settings.bio_ai_db_url else "configured"
    
    configs = [
        ("Redis URL", redis_url),
        ("Java API", settings.java_api_base),
        ("Qdrant", f"{settings.qdrant_host}:{settings.qdrant_port}"),
        ("MySQL DB", db_url),
        ("Debug Mode", str(settings.debug)),
        ("Log Level", settings.log_level),
        ("Dept Permission", str(settings.enable_dept_permission)),
        ("BI Analyze", str(settings.enable_bi_analyze)),
        ("Schema Linking", str(settings.enable_schema_linking)),
    ]
    
    for key, value in configs:
        print(f"│ {key:<18}: {str(value)[:44]:<44} │")
    
    print("└─────────────────────────────────────────────────────────────────┘\n")


async def run_startup_checks(fail_fast: bool = False) -> Dict[str, DependencyHealth]:
    """
    Run startup dependency checks
    
    Args:
        fail_fast: If True, exit process when critical dependencies fail
    
    Returns:
        Dictionary of dependency health status
    """
    _print_banner()
    _print_config_summary()
    
    logger.info("Running startup dependency checks...")
    
    checker = get_health_checker()
    deps = await checker.check_all()
    
    _print_dependency_status(deps)
    
    # Analyze results
    critical_deps = ["redis", "mysql"]
    optional_deps = ["qdrant", "java_api"]
    
    critical_failures = []
    optional_failures = []
    
    for name, health in deps.items():
        if health.status in (DependencyStatus.DOWN, DependencyStatus.UNKNOWN):
            if name in critical_deps:
                critical_failures.append(name)
                logger.error(f"Critical dependency {name} is DOWN: {health.message}")
            else:
                optional_failures.append(name)
                logger.warning(f"Optional dependency {name} is DOWN: {health.message}")
        elif health.status == DependencyStatus.DEGRADED:
            logger.warning(f"Dependency {name} is DEGRADED: {health.message}")
        else:
            logger.info(f"Dependency {name} is OK (latency: {health.latency_ms}ms)")
    
    # Summary
    total = len(deps)
    ok_count = sum(1 for h in deps.values() if h.status == DependencyStatus.OK)
    degraded_count = sum(1 for h in deps.values() if h.status == DependencyStatus.DEGRADED)
    down_count = sum(1 for h in deps.values() if h.status in (DependencyStatus.DOWN, DependencyStatus.UNKNOWN))
    
    summary = f"Startup check complete: {ok_count}/{total} OK, {degraded_count} degraded, {down_count} down"
    
    if critical_failures:
        logger.error(f"{summary} - Critical failures: {critical_failures}")
        if fail_fast:
            logger.critical("Fail-fast enabled. Exiting due to critical dependency failures.")
            sys.exit(1)
    elif optional_failures:
        logger.warning(f"{summary} - Optional failures: {optional_failures}")
    else:
        logger.info(f"{summary} - All dependencies healthy")
    
    return deps


async def check_llm_availability() -> Dict[str, bool]:
    """Check LLM provider availability"""
    results = {}
    
    # Check DeepSeek
    if settings.deepseek_api_key:
        results["deepseek"] = True
        logger.info("DeepSeek API key configured")
    else:
        results["deepseek"] = False
        logger.warning("DeepSeek API key not configured")
    
    # Check Qwen
    if settings.qwen_api_key:
        results["qwen"] = True
        logger.info("Qwen API key configured")
    else:
        results["qwen"] = False
        logger.warning("Qwen API key not configured")
    
    # At least one LLM should be available
    if not any(results.values()):
        logger.error("No LLM provider configured! Chat features will not work.")
    
    return results


def get_startup_info() -> Dict:
    """Get startup information for health endpoints"""
    return {
        "service": SERVICE_NAME,
        "version": SERVICE_VERSION,
        "build_time": BUILD_TIME,
        "git_commit": GIT_COMMIT,
        "startup_time": datetime.now().isoformat(),
        "python_version": sys.version.split()[0],
    }
