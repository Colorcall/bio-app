"""
Base ORM classes and mixins for bio_ai_* tables.
"""

from datetime import datetime

from sqlalchemy import Column, BigInteger, SmallInteger, DateTime
from sqlalchemy.orm import declarative_base

Base = declarative_base()


class TenantMixin:
    """Mixin that adds tenant_id and soft-delete columns."""

    tenant_id = Column(BigInteger, nullable=False, index=True)
    deleted = Column(SmallInteger, nullable=False, default=0, server_default="0")


class TimestampMixin:
    """Mixin that adds create_time and update_time columns."""

    create_time = Column(DateTime, nullable=False, default=datetime.now)
    update_time = Column(DateTime, nullable=True, default=datetime.now, onupdate=datetime.now)
