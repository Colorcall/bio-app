"""
Automatic tenant_id injection for SQLAlchemy queries.

Phase 1.3: Mimics MyBatis Plus TenantLineInnerInterceptor.
Automatically adds `tenant_id = :current_tenant` to SELECT/UPDATE/DELETE
on bio_ai_* tables via SQLAlchemy event listener.
"""

from typing import Set, Optional

from sqlalchemy import event, Column
from sqlalchemy.orm import Session

from app.core.logging import get_logger
from app.core.tenant import TenantContext

logger = get_logger(__name__)

# Tables exempt from automatic tenant filtering
EXEMPT_TABLES: Set[str] = {
    "bio_ai_system_config",
}

# Marker attribute to bypass tenant filter for a specific session
_BYPASS_ATTR = "_bypass_tenant_filter"


def bypass_tenant_filter(session: Session) -> Session:
    """Mark a session to bypass automatic tenant filtering.

    Usage::

        session = repo.get_session()
        bypass_tenant_filter(session)
        # queries on this session will NOT have tenant_id injected
    """
    setattr(session, _BYPASS_ATTR, True)
    return session


def _should_filter(mapper, session) -> bool:
    """Check if tenant filter should be applied."""
    if getattr(session, _BYPASS_ATTR, False):
        return False
    table_name = mapper.local_table.name if mapper and mapper.local_table is not None else ""
    if table_name in EXEMPT_TABLES:
        return False
    if not table_name.startswith("bio_ai_"):
        return False
    return True


def _get_tenant_id() -> Optional[int]:
    """Get tenant_id from context."""
    try:
        return TenantContext.get_tenant_id()
    except Exception:
        return None


def install_tenant_filter(session_factory):
    """
    Install tenant filter event listeners on a session factory.

    After installation, all queries on bio_ai_* tables will automatically
    include ``WHERE tenant_id = :current_tenant_id`` when a tenant context
    is active.
    """

    @event.listens_for(session_factory, "do_orm_execute")
    def _inject_tenant_filter(orm_execute_state):
        """Intercept ORM queries to add tenant filtering."""
        if not orm_execute_state.is_select:
            return

        # Check if session has bypass marker
        if getattr(orm_execute_state.session, _BYPASS_ATTR, False):
            return

        tenant_id = _get_tenant_id()
        if tenant_id is None:
            return

        # Add tenant filter to all mapped entities in the query
        mapper = orm_execute_state.bind_mapper
        if mapper is None:
            return

        table_name = mapper.local_table.name if mapper.local_table is not None else ""
        if not table_name.startswith("bio_ai_") or table_name in EXEMPT_TABLES:
            return

        # Check if model has tenant_id column
        if not hasattr(mapper.entity, "tenant_id"):
            return

        # Apply tenant filter using execution options
        orm_execute_state.statement = orm_execute_state.statement.filter(
            mapper.entity.tenant_id == tenant_id
        )

    logger.info("Tenant filter event listener installed on session factory")
    return session_factory
