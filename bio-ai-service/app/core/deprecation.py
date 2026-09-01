"""
API Deprecation Headers Middleware (Phase 3 — Task 3.5)

Injects ``Sunset`` and ``Deprecation`` headers for endpoints that are
scheduled for removal.  Deprecated endpoints are configured via
``DEPRECATED_ENDPOINTS`` dict.
"""

from datetime import datetime
from typing import Callable, Dict, Optional

from starlette.middleware.base import BaseHTTPMiddleware
from fastapi import Request, Response

from .logging import get_logger

logger = get_logger(__name__)


# Map path prefix → sunset date (ISO‑8601).
# When /v2 is introduced, add /v1 entries here.
DEPRECATED_ENDPOINTS: Dict[str, str] = {
    # Example:
    # "/ai-api/v1/old-endpoint": "2026-12-31T00:00:00Z",
}


class DeprecationMiddleware(BaseHTTPMiddleware):
    """
    Inject RFC 8594 ``Deprecation`` and ``Sunset`` headers for endpoints
    listed in ``DEPRECATED_ENDPOINTS``.
    """

    async def dispatch(self, request: Request, call_next: Callable) -> Response:
        response = await call_next(request)

        path = request.url.path
        for prefix, sunset_date in DEPRECATED_ENDPOINTS.items():
            if path.startswith(prefix):
                response.headers["Deprecation"] = "true"
                response.headers["Sunset"] = sunset_date
                response.headers["Link"] = (
                    '</ai-api/v2/docs>; rel="successor-version"'
                )
                break

        return response
