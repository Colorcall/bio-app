"""
OpenAPI Schema Enhancement Module (Phase 3 — Task 3.1)

Auto-injects ``tenant-id`` and ``X-Trace-ID`` header parameters into all
non-exempt endpoints so that Swagger UI shows them without manual effort.
"""

from typing import List, Sequence

from fastapi import FastAPI
from fastapi.routing import APIRoute


# Paths that should NOT receive the injected headers
EXEMPT_PREFIXES: Sequence[str] = (
    "/ai-api/v1/health",
    "/ai-api/v1/metrics",
    "/ai-api/v1/docs",
    "/ai-api/v1/redoc",
    "/ai-api/v1/openapi.json",
)


def _is_exempt(path: str) -> bool:
    """Check whether *path* is exempt from header injection."""
    for prefix in EXEMPT_PREFIXES:
        if path == prefix or path.startswith(prefix + "/"):
            return True
    return False


def enhance_openapi_schema(app: FastAPI) -> None:
    """
    Walk every registered ``APIRoute`` and inject ``tenant-id`` /
    ``X-Trace-ID`` header parameters into the OpenAPI schema.

    Must be called **after** all routers have been included.
    """
    original_openapi = app.openapi

    def custom_openapi():
        if app.openapi_schema:
            return app.openapi_schema

        schema = original_openapi()

        tenant_param = {
            "name": "tenant-id",
            "in": "header",
            "required": True,
            "description": "租户ID (Tenant ID)",
            "schema": {"type": "integer", "example": 1},
        }
        trace_param = {
            "name": "X-Trace-ID",
            "in": "header",
            "required": False,
            "description": "请求追踪ID (可选, 8位字符串)",
            "schema": {"type": "string", "example": "abc12345"},
        }

        paths = schema.get("paths", {})
        for path, methods in paths.items():
            if _is_exempt(path):
                continue
            for method, operation in methods.items():
                if method in ("get", "post", "put", "delete", "patch"):
                    params: list = operation.setdefault("parameters", [])
                    # Avoid duplicates
                    existing_names = {p.get("name") for p in params}
                    if "tenant-id" not in existing_names:
                        params.insert(0, tenant_param)
                    if "X-Trace-ID" not in existing_names:
                        params.insert(1, trace_param)

        app.openapi_schema = schema
        return schema

    app.openapi = custom_openapi
