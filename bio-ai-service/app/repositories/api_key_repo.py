"""Repository for bio_ai_api_key operations."""

from typing import List, Optional, Dict, Any
from datetime import datetime

from app.models.db.api_key import BioAiApiKey
from app.repositories.base_repo import BaseRepository
from app.core.crypto import get_cipher
from app.core.logging import get_logger

logger = get_logger(__name__)


class ApiKeyRepository(BaseRepository):
    """CRUD operations for API keys with tenant isolation and at-rest encryption."""

    def get_all(self, tenant_id: int) -> List[Dict[str, Any]]:
        session = self.get_session()
        try:
            rows = (
                session.query(BioAiApiKey)
                .filter(BioAiApiKey.tenant_id == tenant_id, BioAiApiKey.deleted == 0)
                .order_by(BioAiApiKey.create_time.desc())
                .all()
            )
            return [self._to_dict(r) for r in rows]
        finally:
            session.close()

    def get_by_id(self, key_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiApiKey)
                .filter(
                    BioAiApiKey.id == int(key_id),
                    BioAiApiKey.tenant_id == tenant_id,
                    BioAiApiKey.deleted == 0,
                )
                .first()
            )
            return self._to_dict(row) if row else None
        finally:
            session.close()

    def create(
        self,
        tenant_id: int,
        provider: str,
        name: str,
        api_key: str,
        base_url: Optional[str] = None,
    ) -> Dict[str, Any]:
        session = self.get_session()
        try:
            cipher = get_cipher()
            encrypted_key = cipher.encrypt(api_key)
            obj = BioAiApiKey(
                tenant_id=tenant_id,
                provider=provider,
                name=name,
                api_key=encrypted_key,
                base_url=base_url,
                status="active",
                create_time=datetime.now(),
                update_time=datetime.now(),
            )
            session.add(obj)
            session.commit()
            return self._to_dict(obj)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def update(self, key_id: str, tenant_id: int, updates: Dict[str, Any]) -> Optional[Dict[str, Any]]:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiApiKey)
                .filter(
                    BioAiApiKey.id == int(key_id),
                    BioAiApiKey.tenant_id == tenant_id,
                    BioAiApiKey.deleted == 0,
                )
                .first()
            )
            if not row:
                return None
            for field in ("name", "base_url", "status"):
                if field in updates and updates[field] is not None:
                    setattr(row, field, updates[field])
            if "api_key" in updates and updates["api_key"] is not None:
                cipher = get_cipher()
                row.api_key = cipher.encrypt(updates["api_key"])
            if "available_models" in updates:
                row.available_models = self._safe_json_dumps(updates["available_models"])
            if "last_verified_at" in updates:
                row.last_verified_at = updates["last_verified_at"]
            row.update_time = datetime.now()
            session.commit()
            return self._to_dict(row)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def delete(self, key_id: str, tenant_id: int) -> bool:
        session = self.get_session()
        try:
            row = (
                session.query(BioAiApiKey)
                .filter(
                    BioAiApiKey.id == int(key_id),
                    BioAiApiKey.tenant_id == tenant_id,
                    BioAiApiKey.deleted == 0,
                )
                .first()
            )
            if not row:
                return False
            row.deleted = 1
            row.update_time = datetime.now()
            session.commit()
            return True
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def _to_dict(self, row: BioAiApiKey) -> Dict[str, Any]:
        cipher = get_cipher()
        decrypted_key = cipher.decrypt(row.api_key) if row.api_key else row.api_key
        return {
            "id": str(row.id),
            "tenant_id": row.tenant_id,
            "provider": row.provider,
            "name": row.name,
            "api_key": decrypted_key,
            "base_url": row.base_url,
            "status": row.status,
            "available_models": self._safe_json_loads(row.available_models) or [],
            "last_verified_at": row.last_verified_at,
            "created_at": row.create_time,
        }

    # ── migration helper ────────────────────────────────────────────

    def encrypt_all_plaintext_keys(self, tenant_id: int) -> int:
        """Encrypt all plaintext API keys for a tenant (one-time migration).

        Returns the number of keys encrypted.
        """
        cipher = get_cipher()
        session = self.get_session()
        count = 0
        try:
            rows = (
                session.query(BioAiApiKey)
                .filter(BioAiApiKey.tenant_id == tenant_id, BioAiApiKey.deleted == 0)
                .all()
            )
            for row in rows:
                if row.api_key and not cipher.is_encrypted(row.api_key):
                    row.api_key = cipher.encrypt(row.api_key)
                    row.update_time = datetime.now()
                    count += 1
            if count:
                session.commit()
                logger.info(f"Encrypted {count} plaintext API keys for tenant {tenant_id}")
            return count
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def rotate_keys(self, tenant_id: int, new_cipher) -> int:
        """Re-encrypt all API keys for a tenant with a new encryption key.

        Returns the number of keys rotated.
        """
        old_cipher = get_cipher()
        session = self.get_session()
        count = 0
        try:
            rows = (
                session.query(BioAiApiKey)
                .filter(BioAiApiKey.tenant_id == tenant_id, BioAiApiKey.deleted == 0)
                .all()
            )
            for row in rows:
                if row.api_key:
                    row.api_key = old_cipher.rotate(row.api_key, new_cipher)
                    row.update_time = datetime.now()
                    count += 1
            if count:
                session.commit()
                logger.info(f"Rotated {count} API keys for tenant {tenant_id}")
            return count
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()
