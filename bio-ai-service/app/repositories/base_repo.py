"""
Base repository with shared DB engine and session management.

Phase 1 improvement: Centralized connection management for all repositories.
"""

import json
from typing import Optional, Any, Dict

from sqlalchemy import create_engine
from sqlalchemy.engine import Engine
from sqlalchemy.orm import sessionmaker, Session

from app.core.config import settings
from app.core.logging import get_logger

logger = get_logger(__name__)

_engine: Optional[Engine] = None
_session_factory: Optional[sessionmaker] = None


def get_db_engine() -> Engine:
    """Get or create the shared database engine."""
    global _engine
    if _engine is None:
        _engine = create_engine(
            settings.bio_ai_db_url,
            pool_pre_ping=True,
            pool_size=5,
            max_overflow=10,
            pool_recycle=3600,
        )
    return _engine


def get_session_factory() -> sessionmaker:
    """Get or create the shared session factory."""
    global _session_factory
    if _session_factory is None:
        _session_factory = sessionmaker(bind=get_db_engine(), expire_on_commit=False)
    return _session_factory


def reset_engine(new_engine: Optional[Engine] = None) -> None:
    """Reset the global engine (used in tests)."""
    global _engine, _session_factory
    _engine = new_engine
    _session_factory = None
    if new_engine is not None:
        _session_factory = sessionmaker(bind=new_engine, expire_on_commit=False)


class BaseRepository:
    """
    Base repository providing session management helpers.

    Subclasses should use ``self.get_session()`` to obtain a session.
    """

    def __init__(self, session_factory: Optional[sessionmaker] = None):
        self._session_factory = session_factory

    @property
    def session_factory(self) -> sessionmaker:
        return self._session_factory or get_session_factory()

    def get_session(self) -> Session:
        """Create a new session. Caller is responsible for closing."""
        return self.session_factory()

    # ---- helpers ----

    @staticmethod
    def _safe_json_loads(value: Any) -> Any:
        """Safely load a JSON string; return None on failure."""
        if value is None:
            return None
        if isinstance(value, (dict, list)):
            return value
        if isinstance(value, str) and value:
            try:
                return json.loads(value)
            except Exception:
                return None
        return None

    @staticmethod
    def _safe_json_dumps(value: Any) -> Optional[str]:
        """Safely dump to JSON string."""
        if value is None:
            return None
        try:
            return json.dumps(value, ensure_ascii=False, default=str)
        except Exception:
            return None
