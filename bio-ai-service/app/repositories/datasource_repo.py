"""Repository for bio_ai_datasource operations."""

from typing import List, Optional, Dict, Any
from datetime import datetime

from app.models.db.datasource import BioAiDatasource
from app.repositories.base_repo import BaseRepository


class DatasourceRepository(BaseRepository):
    """CRUD operations for datasources with tenant isolation."""

    def create(
        self,
        ds_id: str,
        tenant_id: int,
        name: str,
        ds_type: str,
        host: str,
        port: int,
        database: str,
        username: str,
        password: str = None,
        description: str = None,
        status: str = "disconnected",
        table_count: int = 0,
    ) -> bool:
        session = self.get_session()
        try:
            obj = BioAiDatasource(
                id=ds_id,
                tenant_id=tenant_id,
                name=name,
                type=ds_type,
                host=host,
                port=port,
                database_name=database,
                username=username,
                password=password,
                description=description,
                status=status,
                table_count=table_count,
                create_time=datetime.now(),
                update_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get(self, ds_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiDatasource)
                .filter(
                    BioAiDatasource.id == ds_id,
                    BioAiDatasource.tenant_id == tenant_id,
                    BioAiDatasource.deleted == 0,
                )
                .first()
            )
            return self._to_dict(row) if row else None
        finally:
            session.close()

    def list_all(self, tenant_id: int) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiDatasource)
                .filter(BioAiDatasource.tenant_id == tenant_id, BioAiDatasource.deleted == 0)
                .order_by(BioAiDatasource.create_time.desc())
                .all()
            )
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def update(self, ds_id: str, tenant_id: int, **kwargs) -> bool:
        if not kwargs:
            return True
        session = self.get_session()
        try:
            row = (
                session.query(BioAiDatasource)
                .filter(
                    BioAiDatasource.id == ds_id,
                    BioAiDatasource.tenant_id == tenant_id,
                    BioAiDatasource.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            field_mapping = {
                "name": "name",
                "type": "type",
                "host": "host",
                "port": "port",
                "database": "database_name",
                "username": "username",
                "password": "password",
                "description": "description",
                "status": "status",
                "table_count": "table_count",
                "last_connected_at": "last_connected_at",
            }
            for key, value in kwargs.items():
                if key in field_mapping and value is not None:
                    setattr(row, field_mapping[key], value)
            row.update_time = datetime.now()
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def delete(self, ds_id: str, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiDatasource)
                .filter(
                    BioAiDatasource.id == ds_id,
                    BioAiDatasource.tenant_id == tenant_id,
                    BioAiDatasource.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            row.deleted = 1
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    @staticmethod
    def _to_dict(row: BioAiDatasource) -> Dict[str, Any]:
        return {
            "id": row.id,
            "tenant_id": row.tenant_id,
            "name": row.name,
            "type": row.type,
            "host": row.host,
            "port": row.port,
            "database": row.database_name,
            "username": row.username,
            "password": row.password,
            "description": row.description,
            "status": row.status,
            "table_count": row.table_count,
            "last_connected_at": row.last_connected_at,
            "created_at": row.create_time,
            "updated_at": row.update_time,
        }
