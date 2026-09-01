"""Repository for bio_ai_model_config operations."""

from typing import Optional, Dict, Any
from datetime import datetime

from app.models.db.model_config import BioAiModelConfig
from app.repositories.base_repo import BaseRepository


class ModelConfigRepository(BaseRepository):
    """CRUD operations for model configurations with tenant isolation."""

    def get(self, model_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiModelConfig)
                .filter(
                    BioAiModelConfig.model_id == model_id,
                    BioAiModelConfig.tenant_id == tenant_id,
                    BioAiModelConfig.deleted == 0,
                )
                .first()
            )
            return self._to_dict(row) if row else None
        finally:
            session.close()

    def upsert(self, model_id: str, tenant_id: int, config: Dict[str, Any]) -> Dict[str, Any]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiModelConfig)
                .filter(
                    BioAiModelConfig.model_id == model_id,
                    BioAiModelConfig.tenant_id == tenant_id,
                    BioAiModelConfig.deleted == 0,
                )
                .first()
            )
            if row:
                if "enabled" in config:
                    row.enabled = 1 if config["enabled"] else 0
                if "priority" in config:
                    row.priority = config["priority"]
                if "temperature" in config:
                    row.temperature = config["temperature"]
                if "max_tokens" in config:
                    row.max_tokens = config["max_tokens"]
                row.update_time = datetime.now()
            else:
                row = BioAiModelConfig(
                    tenant_id=tenant_id,
                    model_id=model_id,
                    enabled=1 if config.get("enabled", True) else 0,
                    priority=config.get("priority", 0),
                    temperature=config.get("temperature", 0.7),
                    max_tokens=config.get("max_tokens", 4096),
                    create_time=datetime.now(),
                    update_time=datetime.now(),
                )
                session.add(row)
            session.commit()
            return self._to_dict(row)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def get_all(self, tenant_id: int) -> Dict[str, Dict[str, Any]]:
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiModelConfig)
                .filter(BioAiModelConfig.tenant_id == tenant_id, BioAiModelConfig.deleted == 0)
                .all()
            )
            return {r.model_id: self._to_dict(r) for r in rows}
        finally:
            session.close()

    def _to_dict(self, row: BioAiModelConfig) -> Dict[str, Any]:
        return {
            "model_id": row.model_id,
            "enabled": bool(row.enabled),
            "priority": row.priority,
            "temperature": float(row.temperature) if row.temperature else 0.7,
            "max_tokens": row.max_tokens or 4096,
            "config": self._safe_json_loads(row.config_json) or {},
        }
