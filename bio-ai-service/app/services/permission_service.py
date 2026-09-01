"""
Permission Service for Bio-AI Data Chat.
Calls Java API to get user's department permission scope.
"""

import logging
from typing import List, Optional
from dataclasses import dataclass

from app.core.config import settings
from app.core.tenant import TenantContext
from app.core.http_client import get_java_client, CircuitOpenError

logger = logging.getLogger(__name__)


class DataPermissionError(Exception):
    """Custom exception for permission-related errors."""
    pass


@dataclass
class DeptPermission:
    """Department permission data from Java API."""
    tenant_id: int
    user_id: int
    dept_id: Optional[int]
    dept_ids: List[int]
    is_admin: bool


class PermissionService:
    """
    Service for fetching user's department permission scope from Java API.
    Used for Text2SQL row-level permission injection.
    """
    
    def __init__(self, java_api_base: Optional[str] = None, timeout: float = 10.0):
        """
        Initialize Permission Service.
        
        Uses the shared JavaApiClient (connection pool + circuit breaker).
        
        Args:
            java_api_base: Base URL for Java API (e.g., http://localhost:48080)
            timeout: Request timeout in seconds
        """
        self.java_api_base = java_api_base or settings.java_api_base
        self.timeout = timeout
        self._java_client = get_java_client()
    
    async def get_dept_permission(
        self,
        access_token: str,
        datasource_id: Optional[int] = None
    ) -> DeptPermission:
        """
        Get user's department permission scope from Java API.
        
        Args:
            access_token: OAuth2 access token for authentication
            datasource_id: Optional datasource ID for future per-datasource rules
            
        Returns:
            DeptPermission object with dept_ids and is_admin flag
            
        Raises:
            PermissionError: If API call fails or returns error
        """
        url = f"{self.java_api_base}/system/bio-ai/data-permission/dept-ids"
        
        params = {}
        if datasource_id:
            params["datasourceId"] = datasource_id
        
        headers = {
            "Authorization": f"Bearer {access_token}",
            "tenant-id": str(TenantContext.get_tenant_id() or 1)
        }
        
        try:
            path = "/system/bio-ai/data-permission/dept-ids"
            response = await self._java_client.get(
                path,
                params=params,
                token=access_token,
                tenant_id=int(headers.get("tenant-id", 1)),
            )
            
            data = response.json()
            
            if data.get("code") != 0:
                msg = data.get("msg", "Unknown error")
                logger.error(f"Permission API returned error: {msg}")
                raise DataPermissionError(f"Permission API error: {msg}")
            
            result = data.get("data", {})
            
            return DeptPermission(
                tenant_id=result.get("tenantId", 1),
                user_id=result.get("userId", 0),
                dept_id=result.get("deptId"),
                dept_ids=result.get("deptIds", []),
                is_admin=result.get("isAdmin", False)
            )
                
        except CircuitOpenError as e:
            logger.error(f"Permission API circuit breaker open: {e}")
            raise DataPermissionError(f"Permission API unavailable (circuit open): {e}")
        except Exception as e:
            logger.error(f"Permission API request failed: {e}")
            raise DataPermissionError(f"Permission API request failed: {e}")
    
    async def get_dept_permission_with_fallback(
        self,
        access_token: str,
        tenant_id: int,
        user_id: int,
        datasource_id: Optional[int] = None,
    ) -> tuple:
        """
        B2: Get department permission with fallback policy.
        
        Returns:
            Tuple of (DeptPermission, fallback_used: bool, fallback_mode: str)
        """
        from app.core.config import get_settings
        settings = get_settings()
        fallback_mode = settings.permission_fallback_mode
        
        try:
            perm = await self.get_dept_permission(access_token, datasource_id)
            return perm, False, ""
        except DataPermissionError as e:
            logger.warning(f"Permission service unavailable, using fallback mode '{fallback_mode}': {e}")
            
            if fallback_mode == "deny":
                raise DataPermissionError(f"Permission service unavailable and fallback mode is 'deny': {e}")
            elif fallback_mode == "admin":
                # Dev mode: allow all (dangerous in production)
                logger.warning("B2 FALLBACK: Using admin mode - all permissions granted")
                return DeptPermission(
                    tenant_id=tenant_id,
                    user_id=user_id,
                    dept_id=None,
                    dept_ids=[],
                    is_admin=True,
                ), True, "admin"
            else:  # skip_dept_only (default, safest)
                # Keep tenant filter but skip dept filter
                logger.info("B2 FALLBACK: Using skip_dept_only mode - tenant filter active, dept filter skipped")
                return DeptPermission(
                    tenant_id=tenant_id,
                    user_id=user_id,
                    dept_id=None,
                    dept_ids=[],  # Empty dept_ids means no dept filter will be applied
                    is_admin=False,
                ), True, "skip_dept_only"
    
    async def get_dept_permission_from_context(
        self,
        datasource_id: Optional[int] = None
    ) -> DeptPermission:
        """
        Get permission using token from current request context.
        
        This method extracts the access token from the current request context
        and calls get_dept_permission.
        
        Args:
            datasource_id: Optional datasource ID
            
        Returns:
            DeptPermission object
        """
        from app.core.auth import get_current_token
        
        token = get_current_token()
        if not token:
            raise DataPermissionError("No access token in context")
        
        return await self.get_dept_permission(token, datasource_id)


# Global instance
_permission_service: Optional[PermissionService] = None


def get_permission_service() -> PermissionService:
    """Get or create the global permission service instance."""
    global _permission_service
    if _permission_service is None:
        _permission_service = PermissionService()
    return _permission_service
